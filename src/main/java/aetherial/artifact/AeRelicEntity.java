package aetherial.artifact;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Persistent visible find. Server-side interaction marks it depleted before handing out its one reward. */
public final class AeRelicEntity extends Entity {
    private static final EntityDataAccessor<Integer> KIND =
        SynchedEntityData.defineId(AeRelicEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CLAIMED =
        SynchedEntityData.defineId(AeRelicEntity.class, EntityDataSerializers.BOOLEAN);
    private boolean wasNear;
    private long nextApproachAt;
    private long secondNoteAt = -1;
    private float motePhase;

    public AeRelicEntity(EntityType<? extends AeRelicEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(CLAIMED, false);
    }

    public int kind() {
        return this.entityData.get(KIND);
    }

    public void setKind(int kind) {
        if (kind < 0 || kind >= AeArtifactEncounters.REWARDS.length) throw new IllegalArgumentException("relic kind");
        this.entityData.set(KIND, kind);
    }

    public boolean claimed() {
        return this.entityData.get(CLAIMED);
    }

    public float motePhase() {
        return this.motePhase;
    }

    @Override
    public void tick() {
        super.tick();
        boolean near = !this.level().getEntitiesOfClass(Player.class,
            this.getBoundingBox().inflate(RelicCueTiming.APPROACH_RADIUS),
            player -> !player.isSpectator() && player.distanceToSqr(this) <=
                RelicCueTiming.APPROACH_RADIUS * RelicCueTiming.APPROACH_RADIUS).isEmpty();
        if (this.level().isClientSide()) {
            // A small cluster of amethyst motes rotates until a player approaches the Quiet Monolith.
            // Holding the phase gives a visible stillness; stopping particle emission would only fade away.
            if (this.kind() == 2 && !near && !this.claimed()) this.motePhase += .07F;
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        long now = level.getGameTime();
        if (this.kind() == 0 && !this.claimed() && this.tickCount % 20 == 0) {
            for (int step = 0; step < 7; step++) {
                level.sendParticles(ParticleTypes.END_ROD, this.getX() + .45 * Math.sin(step * 1.6),
                    this.getY() - step - .2, this.getZ() + .45 * Math.cos(step * 1.6),
                    1, .04, .04, .04, .005);
            }
        }
        if (this.kind() == 5) {
            if (RelicCueTiming.startDoubleChime(near, this.wasNear, this.claimed(), now, this.nextApproachAt)) {
                this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, .9F, 1.0F);
                this.secondNoteAt = now + RelicCueTiming.SECOND_NOTE_DELAY;
                this.nextApproachAt = now + RelicCueTiming.APPROACH_COOLDOWN;
            }
            if (RelicCueTiming.playSecondNote(this.claimed(), now, this.secondNoteAt)) {
                this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, .9F, 1.25F);
                this.secondNoteAt = -1;
            }
        }
        this.wasNear = near;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (!(this.level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (this.claimed()) return InteractionResult.SUCCESS;
        // The server thread serializes player interactions. Set and dirty state before payout so another
        // player, a reload, or a rapid double click cannot observe an unclaimed reward after delivery.
        this.entityData.set(CLAIMED, true);
        this.secondNoteAt = -1;
        this.setCustomName(Component.literal(AeArtifactEncounters.NAMES[this.kind()] + " (Depleted)"));
        if (this.kind() == 1) this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, .65F);
        this.gameEvent(net.minecraft.world.level.gameevent.GameEvent.CONTAINER_OPEN, player);
        ItemStack reward = new ItemStack(AeArtifacts.item(AeArtifactEncounters.REWARDS[this.kind()]));
        if (!player.getInventory().add(reward)) player.drop(reward, false);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("kind", this.kind());
        output.putBoolean("claimed", this.claimed());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.setKind(Math.clamp(input.getIntOr("kind", 0), 0, AeArtifactEncounters.REWARDS.length - 1));
        this.entityData.set(CLAIMED, input.getBooleanOr("claimed", false));
    }
}
