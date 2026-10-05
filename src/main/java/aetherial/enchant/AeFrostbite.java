package aetherial.enchant;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.ItemTags;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import aetherial.AeConfig;

/** Server-side Frostbite hits and short-lived movement effects. */
public final class AeFrostbite {
    public static final Identifier SLOW_ID = Identifier.fromNamespaceAndPath("aetherial", "frostbite_slow");
    public static final Identifier FREEZE_ID = Identifier.fromNamespaceAndPath("aetherial", "frostbite_freeze");

    // The weak keys let an unloaded target go without retaining its level. A two-second combat window is not
    // persisted through unloading, because the client-facing modifiers are transient and cannot outlive it.
    private static final Map<LivingEntity, State> ACTIVE = new WeakHashMap<>();
    private static boolean insideOwnDamage;
    private static final ThreadLocal<Double> FORCED_ROLL = new ThreadLocal<>();

    private AeFrostbite() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeFrostbite::onDamageDealt);
        gameBus.addListener(AeFrostbite::onEntityTick);
    }

    // Echo and Arcing use playerAttack sources for kill credit. Their guard is essential in addition to checking
    // the damage type: otherwise an Echo on a Frostbite weapon counts as a second swing and shatters immediately.
    static boolean isInsideOwnDamage() {
        return insideOwnDamage;
    }

    public static double forceFreezeRollForTests(double roll) {
        Double previous = FORCED_ROLL.get();
        if (Double.isNaN(roll)) FORCED_ROLL.remove();
        else FORCED_ROLL.set(roll);
        return previous == null ? Double.NaN : previous;
    }

    /** The client receives the attribute modifier, so jump suppression uses it as the synced freeze marker. */
    public static boolean isFrozen(LivingEntity target) {
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(FREEZE_ID);
    }

    private static void onDamageDealt(LivingDamageEvent.Post event) {
        if (insideOwnDamage || AeNativePowerHandler.isInsideOwnDamage()
                || !(event.getEntity().level() instanceof ServerLevel level)
                || !(event.getSource().getEntity() instanceof Player player)
                || event.getSource().getDirectEntity() != player
                || !event.getSource().is(DamageTypes.PLAYER_ATTACK)) {
            return;
        }

        LivingEntity target = event.getEntity();
        if (player.isAlliedTo(target)) return;
        ItemStack weapon = player.getMainHandItem();
        if (!weapon.is(ItemTags.SWORDS) && !weapon.is(ItemTags.AXES)) return;
        int rank = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.FROSTBITE).map(weapon::getEnchantmentLevel).orElse(0);
        if (rank <= 0) return;

        long now = level.getGameTime();
        State old = ACTIVE.get(target);
        boolean shatters = old != null && FrostbiteRules.active(now, old.freezeUntil);
        // An absorbed blow still strikes a frozen target. Inflicted damage is captured before absorption;
        // a fully blocked or failed attack stays zero and cannot shatter. Ordinary procs need health damage.
        if (event.getHealthDamage() <= 0.0F && (!shatters || event.getInflictedDamage() <= 0.0F)) return;
        double slow = FrostbiteRules.slowFraction(rank, AeConfig.FROSTBITE_SLOW_I.get(),
            AeConfig.FROSTBITE_SLOW_II.get(), AeConfig.FROSTBITE_SLOW_III.get());
        State state = new State(now + AeConfig.FROSTBITE_SLOW_TICKS.get(), shatters ? 0L
            : old == null ? 0L : old.freezeUntil, slow);

        // A shatter ends this freeze. It does not roll another one from the same hit, which would otherwise
        // convert a successful finish into a fresh lockout without another swing.
        if (!shatters && !isBoss(target)
                && FrostbiteRules.freezes(rank, false, AeConfig.FROSTBITE_FREEZE_CHANCE.get(), roll(level))) {
            state.freezeUntil = now + AeConfig.FROSTBITE_FREEZE_TICKS.get();
        }
        ACTIVE.put(target, state);
        syncModifiers(target, state, now);
        long start = old != null && now < old.slowUntil && !shatters ? old.visualStart : now;
        state.visualStart = start;
        target.setData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL,
            new FrostbiteVisual(start, state.slowUntil, state.freezeUntil));

        if (shatters) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + target.getBbHeight() * 0.5,
                target.getZ(), 24, 0.7, 0.7, 0.7, 0.08);
            insideOwnDamage = true;
            try {
                shatterKill(level, target, player);
                releaseShards(level, target, player);
            } finally {
                insideOwnDamage = false;
            }
        }
    }

    private static double roll(ServerLevel level) {
        Double held = FORCED_ROLL.get();
        return held == null ? level.getRandom().nextDouble() : held;
    }

    public static boolean isBoss(LivingEntity entity) {
        return entity instanceof WitherBoss || entity instanceof EnderDragon || entity.is(Tags.EntityTypes.BOSSES);
    }

    public static int releaseShards(ServerLevel level, LivingEntity target, Player player) {
        double radius = AeConfig.FROSTBITE_SHARD_RADIUS.get();
        if (radius <= 0.0) return 0;
        int emitted = 0;
        double rotation = level.getRandom().nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < 8; i++) {
            // Randomize within eight angular sectors so every shatter reads as an outward circle while
            // trajectories still differ. No target seeking: enemies have to intersect a real splinter.
            double angle = rotation + (i + level.getRandom().nextDouble()) * Math.PI / 4.0;
            double speed = 0.4 + level.getRandom().nextDouble() * 0.2;
            FrostShard shard = aetherial.registry.AeEntities.FROST_SHARD.get().create(level,
                net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if (shard == null) continue;
            shard.launch(player, target, new Vec3(Math.cos(angle) * speed,
                0.08 + level.getRandom().nextDouble() * 0.18, Math.sin(angle) * speed),
                AeConfig.FROSTBITE_SHARD_DAMAGE.get().floatValue(), radius);
            if (level.addFreshEntity(shard)) emitted++;
        }
        return emitted;
    }

    private static void shatterKill(ServerLevel level, LivingEntity target, Player player) {
        if (!target.isAlive() || isBoss(target)) return;
        // Shatter is explicitly lethal, not a damage bonus. Native generic-kill damage remains lethal through
        // armor, resistance and absorption while running death, loot and experience with player attribution.
        target.invulnerableTime = 0;
        var kill = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.GENERIC_KILL);
        target.hurtServer(level, new net.minecraft.world.damagesource.DamageSource(kill, player), Float.MAX_VALUE);
    }

    private static void onEntityTick(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof LivingEntity living) || !(entity.level() instanceof ServerLevel level)) return;
        State state = ACTIVE.get(living);
        if (state == null) return;
        long now = level.getGameTime();
        syncModifiers(living, state, now);
        if (!FrostbiteRules.active(now, state.slowUntil)
                && !FrostbiteRules.active(now, state.freezeUntil)) {
            ACTIVE.remove(living);
            if (living.hasData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL)) {
                living.setData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL, FrostbiteVisual.EMPTY);
            }
        } else if (FrostbiteRules.active(now, state.freezeUntil)) {
            // Attribute zero blocks voluntary motion; clearing the old horizontal impulse also keeps a mob
            // from sliding away for the first tick of a freeze. Gravity remains active and fall damage normal.
            Vec3 motion = living.getDeltaMovement();
            if (motion.x != 0.0 || motion.z != 0.0) {
                living.setDeltaMovement(0.0, motion.y, 0.0);
            }
        }
    }

    private static void syncModifiers(LivingEntity target, State state, long now) {
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            if (FrostbiteRules.active(now, state.slowUntil)) {
                speed.addOrUpdateTransientModifier(new AttributeModifier(SLOW_ID, -state.slow,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            } else {
                speed.removeModifier(SLOW_ID);
            }
            if (FrostbiteRules.active(now, state.freezeUntil)) {
                speed.addOrUpdateTransientModifier(new AttributeModifier(FREEZE_ID, -1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            } else {
                speed.removeModifier(FREEZE_ID);
            }
        }
    }

    private static final class State {
        private final long slowUntil;
        private long freezeUntil;
        private final double slow;
        private long visualStart;

        private State(long slowUntil, long freezeUntil, double slow) {
            this.slowUntil = slowUntil;
            this.freezeUntil = freezeUntil;
            this.slow = slow;
        }
    }
}
