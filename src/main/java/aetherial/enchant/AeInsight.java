package aetherial.enchant;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.function.IntToDoubleFunction;
import java.util.function.Supplier;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

/**
 * Pays Insight's extra XP at the mob's existing experience-drop event. The ordinary essence listener then
 * converts that augmented XP once, using its established fractional rate and without a second essence roll.
 */
public final class AeInsight {
    private static final ThreadLocal<ArrayDeque<Attack>> ATTACKS = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<ArrayDeque<DamageSource>> DEATHS = ThreadLocal.withInitial(ArrayDeque::new);
    private static volatile IntToDoubleFunction rateSource = InsightBonus::defaultRate;

    private AeInsight() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EventPriority.HIGHEST, AeInsight::onExperienceDrop);
    }

    /** Main binds this to config getters; the defaults remain usable before config loading. */
    public static void setRateSource(IntToDoubleFunction source) {
        rateSource = Objects.requireNonNull(source);
    }

    public static boolean duringPrimaryHit(Player attacker, Entity target, DamageSource source,
                                           ItemStack strikingItem, Supplier<Boolean> hit) {
        boolean swordOrAxe = strikingItem.is(ItemTags.SWORDS) || strikingItem.is(ItemTags.AXES);
        int level = swordOrAxe
            ? AeEnchantmentLevels.of(attacker.level(), strikingItem, AeEnchantments.INSIGHT) : 0;
        float charge = attacker.getAttackStrengthScale(0.5F);
        ArrayDeque<Attack> stack = ATTACKS.get();
        // Even an ineligible nested attack must shadow its parent; otherwise the parent could claim the
        // nested killing blow when an enchantment or another mod attacks from inside hurtOrSimulate.
        stack.push(new Attack(attacker, target, source, charge, level, swordOrAxe));
        try {
            return hit.get();
        } finally {
            stack.pop();
            if (stack.isEmpty()) ATTACKS.remove();
        }
    }

    public static void duringDeathLoot(DamageSource source, Runnable drops) {
        ArrayDeque<DamageSource> stack = DEATHS.get();
        stack.push(source);
        try {
            drops.run();
        } finally {
            stack.pop();
            if (stack.isEmpty()) DEATHS.remove();
        }
    }

    /** Damage events alone cannot tell a primary melee blow from a sweep or another player-attributed hit. */
    public static boolean isPrimaryHit(Player attacker, Entity target, DamageSource source) {
        Attack attack = ATTACKS.get().peek();
        return attack != null && attack.attacker == attacker && attack.target == target && attack.source == source;
    }

    private static void onExperienceDrop(LivingExperienceDropEvent event) {
        Attack attack = ATTACKS.get().peek();
        DamageSource deathSource = DEATHS.get().peek();
        if (attack == null || deathSource == null || attack.paid || attack.target != event.getEntity()
                || attack.attacker != event.getAttackingPlayer() || attack.source != deathSource
                || event.getEntity() instanceof Player) return;

        int base = event.getDroppedExperience();
        if (!InsightBonus.qualifies(attack.charge, attack.level, attack.swordOrAxe, base)) return;
        attack.paid = true;
        int extra = InsightBonus.extraExperience(base, rateSource.applyAsDouble(attack.level),
            attack.attacker.getRandom().nextDouble());
        if (extra > 0) event.setDroppedExperience(base + extra);
    }

    private static final class Attack {
        private final Player attacker;
        private final Entity target;
        private final DamageSource source;
        private final float charge;
        private final int level;
        private final boolean swordOrAxe;
        private boolean paid;

        private Attack(Player attacker, Entity target, DamageSource source, float charge, int level,
                       boolean swordOrAxe) {
            this.attacker = attacker;
            this.target = target;
            this.source = source;
            this.charge = charge;
            this.level = level;
            this.swordOrAxe = swordOrAxe;
        }
    }
}
