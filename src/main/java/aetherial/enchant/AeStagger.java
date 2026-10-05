package aetherial.enchant;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.IntToDoubleFunction;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Slows the mob's attack timers after an eligible primary sword or axe hit. */
public final class AeStagger {
    private static final Map<Mob, State> ACTIVE = new WeakHashMap<>();
    private static volatile IntToDoubleFunction chanceSource = StaggerRules::chance;
    private static volatile IntToDoubleFunction slowSource = StaggerRules::slow;
    private static volatile double forcedRoll = Double.NaN;

    private AeStagger() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeStagger::onDamage);
    }

    public static void setChanceSource(IntToDoubleFunction source) {
        chanceSource = java.util.Objects.requireNonNull(source);
    }

    public static void setSlowSource(IntToDoubleFunction source) {
        slowSource = java.util.Objects.requireNonNull(source);
    }

    /** Deterministic game-test seam; returns the preceding override for restoration. */
    public static double forceRollForTests(double roll) {
        double previous = forcedRoll;
        forcedRoll = roll;
        return previous;
    }

    private static void onDamage(LivingDamageEvent.Post event) {
        if (event.getHealthDamage() <= 0.0F || AeNativePowerHandler.isInsideOwnDamage()
                || AeFrostbite.isInsideOwnDamage() || AePilferHandler.isInsideSweep()
                || !(event.getEntity() instanceof Mob mob)
                || !(mob.level() instanceof ServerLevel level)
                || !event.getSource().is(DamageTypes.PLAYER_ATTACK)
                || !(event.getSource().getDirectEntity() instanceof Player attacker)
                || event.getSource().getEntity() != attacker
                || !AeInsight.isPrimaryHit(attacker, mob, event.getSource())
                || !eligibleVictim(mob)) {
            return;
        }
        ItemStack weapon = attacker.getMainHandItem();
        if (!weapon.is(ItemTags.SWORDS) && !weapon.is(ItemTags.AXES)) {
            return;
        }
        int enchantLevel = AeEnchantmentLevels.of(level, weapon, AeEnchantments.STAGGER);
        double chance = Math.clamp(chanceSource.applyAsDouble(enchantLevel), 0.0, 1.0);
        double roll = Double.isNaN(forcedRoll) ? level.getRandom().nextDouble() : forcedRoll;
        if (enchantLevel > 0 && roll < chance) {
            apply(mob, Math.clamp(slowSource.applyAsDouble(enchantLevel), 0.0, 1.0));
        }
    }

    public static boolean eligibleVictim(LivingEntity victim) {
        return victim instanceof Mob && victim.getType() != EntityTypes.WITHER
            && victim.getType() != EntityTypes.ENDER_DRAGON && victim.getType() != EntityTypes.WARDEN;
    }

    /** A stronger reproc wins and a successful later hit renews the 3-second window. */
    public static void apply(Mob mob, double slow) {
        if (!(mob.level() instanceof ServerLevel level) || !eligibleVictim(mob) || slow <= 0.0) {
            return;
        }
        State previous = ACTIVE.get(mob);
        long now = level.getGameTime();
        double strength = previous != null && now < previous.expiresAt()
            ? Math.max(previous.slow(), slow) : slow;
        ACTIVE.put(mob, new State(now, now + StaggerRules.DURATION_TICKS, strength));
    }

    public static boolean active(Mob mob) {
        return state(mob) != null;
    }

    /** Called by attack-goal mixins; navigation, aim, movement and damage still tick normally. */
    public static boolean holdAttackTick(Mob mob) {
        return holdAttackTick(mob, 1);
    }

    public static boolean holdAttackTick(Mob mob, int tickInterval) {
        if (!(mob.level() instanceof ServerLevel)) {
            return false;
        }
        State state = state(mob);
        return state != null && StaggerRules.hold(mob.level().getGameTime() - state.appliedAt(), state.slow(), tickInterval);
    }

    /** Brain melee uses a memory expiry instead of a per-goal countdown. */
    public static long adjustedBrainCooldown(Mob mob, long ordinaryTicks) {
        State state = state(mob);
        if (state == null || ordinaryTicks <= 0) {
            return ordinaryTicks;
        }
        return StaggerRules.adjustedCooldown(ordinaryTicks, state.appliedAt(),
            mob.level().getGameTime(), state.slow());
    }

    private static State state(Mob mob) {
        State state = ACTIVE.get(mob);
        if (state != null && mob.level().getGameTime() >= state.expiresAt()) {
            ACTIVE.remove(mob);
            return null;
        }
        return state;
    }

    private record State(long appliedAt, long expiresAt, double slow) {}
}
