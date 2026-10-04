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
import net.minecraft.world.phys.AABB;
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
                || !event.getSource().is(DamageTypes.PLAYER_ATTACK)
                || event.getHealthDamage() <= 0.0F) {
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

        if (shatters) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + target.getBbHeight() * 0.5,
                target.getZ(), 24, 0.7, 0.7, 0.7, 0.08);
            insideOwnDamage = true;
            try {
                strike(level, target, player, AeConfig.FROSTBITE_SHATTER_DAMAGE.get().floatValue());
                double radius = AeConfig.FROSTBITE_SHARD_RADIUS.get();
                AABB reach = target.getBoundingBox().inflate(radius);
                for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, reach,
                        other -> other != target && other != player && other.isAlive() && !other.isSpectator()
                            && !player.isAlliedTo(other) && !isBoss(other)
                            && FrostbiteRules.inShardRange(other.distanceToSqr(target), radius))) {
                    strike(level, nearby, player, AeConfig.FROSTBITE_SHARD_DAMAGE.get().floatValue());
                }
            } finally {
                insideOwnDamage = false;
            }
        }
    }

    private static double roll(ServerLevel level) {
        Double held = FORCED_ROLL.get();
        return held == null ? level.getRandom().nextDouble() : held;
    }

    private static boolean isBoss(LivingEntity entity) {
        return entity instanceof WitherBoss || entity instanceof EnderDragon || entity.is(Tags.EntityTypes.BOSSES);
    }

    private static void strike(ServerLevel level, LivingEntity target, Player player, float amount) {
        if (amount <= 0.0F || !target.isAlive()) return;
        // Fresh melee damage grants ten ticks of invulnerability. A smaller follow-up would be swallowed,
        // so the shatter and each shard get their own genuine damage call after clearing that window.
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().playerAttack(player), amount);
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

        private State(long slowUntil, long freezeUntil, double slow) {
            this.slowUntil = slowUntil;
            this.freezeUntil = freezeUntil;
            this.slow = slow;
        }
    }
}
