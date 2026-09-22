package aetherial.essence;

import java.util.List;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import aetherial.registry.AeEntities;

/**
 * A mote of essence lying in the world, waiting to be walked over.
 *
 * <p>Essence behaves like a second experience bar (settled 2026-09-21), and this is the half a player actually
 * sees: it drops, it scatters, it drifts towards you and it goes into the bank on contact. An invisible
 * resource that simply appeared in a number was the cost section 10 accepted when the pool was designed; this
 * is that cost being paid back.
 *
 * <p><b>Not a subclass of {@code ExperienceOrb}, and that is a correctness decision rather than a stylistic
 * one.</b> Inheriting it would have brought the physics, the despawn and a renderer for free — but its merging
 * is {@code private}, cannot be overridden, and looks for neighbours with
 * {@code EntityTypeTest.forClass(ExperienceOrb.class)}. A subclass satisfies that test, so vanilla orbs and
 * essence orbs would merge into one another and quietly turn one resource into the other. There is no way to
 * refuse that from a subclass, so the physics below are written out instead — modelled on vanilla's closely
 * enough that they feel the same, and deliberately without merging at all.
 *
 * <p><b>No merging means orbs must be few by construction</b>, which is what {@link #award} is for: a drop is
 * split into a handful of motes rather than one per point, exactly as vanilla splits experience.
 */
public class EssenceOrb extends Entity {
    /**
     * Synchronised because the renderer sizes the mote from it — a big drop should look like one. The client
     * never reads it for anything but drawing; what it is worth is decided on the server.
     */
    private static final EntityDataAccessor<Integer> DATA_VALUE =
        SynchedEntityData.defineId(EssenceOrb.class, EntityDataSerializers.INT);

    /** Vanilla's own lifetime for an experience orb. Five minutes, then it is gone. */
    private static final int LIFETIME_TICKS = 6000;

    /** How far a mote will notice a player and start drifting. Vanilla's number. */
    private static final double FOLLOW_RANGE = 8.0;

    /**
     * The largest a single mote may be.
     *
     * <p>A cap rather than a fixed size, so that a big death scatters several motes and reads as a big loss.
     * Without it a hundred points would be one mote and a player would see no difference between losing a
     * little and losing a lot.
     */
    private static final int MAX_PER_ORB = 24;

    private int age;

    private @Nullable Player following;

    public EssenceOrb(EntityType<? extends EssenceOrb> type, Level level) {
        super(type, level);
    }

    /**
     * Scatters {@code points} of essence at {@code pos} as a handful of motes.
     *
     * <p>Split rather than dropped whole, for the reason on {@link #MAX_PER_ORB}: the size of the scatter is
     * the only feedback a player gets about how much they just lost or earned, and one mote says nothing.
     *
     * <p>Each mote is given a small random shove so a scatter spreads instead of stacking in one column, which
     * is also what stops several motes occupying one position and being collected as though they were one.
     */
    public static void award(ServerLevel level, Vec3 pos, int points) {
        int remaining = points;
        while (remaining > 0) {
            int value = Math.min(remaining, MAX_PER_ORB);
            remaining -= value;

            EssenceOrb orb = new EssenceOrb(AeEntities.ESSENCE_ORB.get(), level);
            orb.setValue(value);
            orb.setPos(pos.x, pos.y, pos.z);
            orb.setDeltaMovement(
                (level.getRandom().nextDouble() - 0.5) * 0.2,
                level.getRandom().nextDouble() * 0.2 + 0.1,
                (level.getRandom().nextDouble() - 0.5) * 0.2);
            level.addFreshEntity(orb);
        }
    }

    /** What this mote is worth. Never negative; a mote worth nothing would be a thing that cannot be collected. */
    public int value() {
        return Math.max(0, this.entityData.get(DATA_VALUE));
    }

    public void setValue(int value) {
        this.entityData.set(DATA_VALUE, Math.max(0, value));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        entityData.define(DATA_VALUE, 0);
    }

    /** Vanilla's orb gravity. A mote should hang in the air the way experience does, not fall like an item. */
    @Override
    protected double getDefaultGravity() {
        return 0.03;
    }

    @Override
    protected float getAirDrag() {
        return 0.98F;
    }

    /**
     * Gravity, drift towards a nearby player, and a five-minute life.
     *
     * <p>Written out rather than inherited — see the class javadoc for why a subclass of {@code ExperienceOrb}
     * was not an option — and kept close to vanilla's shape so that a mote reads as a sibling of an experience
     * orb rather than as something from a different game.
     */
    @Override
    public void tick() {
        super.tick();

        if (!this.level().noCollision(this.getBoundingBox())) {
            // Inside a block: do not add gravity, or the mote grinds into the floor and jitters there.
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
        } else {
            this.applyGravity();
        }

        this.followNearbyPlayer();
        this.move(MoverType.SELF, this.getDeltaMovement());

        float friction = this.getAirDrag();
        this.setDeltaMovement(this.getDeltaMovement().scale(friction));
        if (this.onGround()) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, -0.5, 1.0));
        }

        // Server side only: the client runs this tick too, and a mote that counted its own age on both sides
        // would despawn on the client first and flicker back when the next sync arrived.
        if (!this.level().isClientSide()) {
            this.age++;
            if (this.age >= LIFETIME_TICKS) {
                this.discard();
            }
        }
    }

    /**
     * Drifts towards the nearest player within {@link #FOLLOW_RANGE}.
     *
     * <p>The pull strengthens as the mote gets closer, which is vanilla's curve and the reason experience feels
     * like it is being <i>collected</i> rather than walked into. A spectator is never followed.
     */
    private void followNearbyPlayer() {
        if (this.following == null
                || this.following.isSpectator()
                || this.following.distanceToSqr(this) > FOLLOW_RANGE * FOLLOW_RANGE) {
            this.following = this.nearestCollector();
        }
        if (this.following == null) {
            return;
        }

        Vec3 delta = new Vec3(
            this.following.getX() - this.getX(),
            this.following.getY() + this.following.getEyeHeight() / 2.0 - this.getY(),
            this.following.getZ() - this.getZ());

        double pull = 1.0 - Math.sqrt(delta.lengthSqr()) / FOLLOW_RANGE;
        if (pull > 0.0) {
            this.setDeltaMovement(this.getDeltaMovement().add(delta.normalize().scale(pull * pull * 0.1)));
        }
    }

    private @Nullable Player nearestCollector() {
        List<Player> nearby = this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(FOLLOW_RANGE),
            player -> !player.isSpectator() && !player.isDeadOrDying());

        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Player player : nearby) {
            double distance = player.distanceToSqr(this);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = player;
            }
        }
        return best;
    }

    /**
     * Banks the mote and removes it.
     *
     * <p>Server side only, because the bank is authoritative state — {@code AeEssence.gain} takes a
     * {@code ServerPlayer} for exactly this reason. {@code takeXpDelay} is reused as the pickup throttle so that
     * essence and experience cannot both be hoovered on the same tick and produce two pickup animations at
     * once; it is vanilla's field for "this player just collected something".
     */
    @Override
    public void playerTouch(Player player) {
        if (!(player instanceof ServerPlayer collector) || player.takeXpDelay != 0) {
            return;
        }

        player.takeXpDelay = 2;
        player.take(this, 1);
        AeEssence.gain(collector, this.value());
        this.discard();
    }

    /**
     * A mote cannot be hurt, so nothing here damages it and it never dies to fire, lava or a hit.
     *
     * <p>Abstract on {@code Entity} at 26.2, so this is a required answer rather than an omission. False means
     * the damage did not apply: a mote burns up on its own timer or is collected, and nothing else removes it.
     * Lava in particular must <b>not</b> destroy one — a scatter that fell into lava would take a player's bank
     * with it and there would be no way to tell that is what happened.
     */
    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("value", this.value());
        output.putInt("age", this.age);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.setValue(input.getIntOr("value", 0));
        this.age = input.getIntOr("age", 0);
    }
}
