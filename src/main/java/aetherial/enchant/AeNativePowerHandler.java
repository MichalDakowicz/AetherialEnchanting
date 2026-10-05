package aetherial.enchant;

import java.util.Comparator;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import aetherial.integrity.AeIntegrity;
import aetherial.integrity.AeIntegrityGrant;
import aetherial.registry.AeDataComponents;

/**
 * Section 9's four backlash-native powers, done to entities in a world.
 *
 * <p>Siphon, Echo and Arcing read the blow that has just landed; Stasis reads the blow that is about to. None
 * of them could be a data-driven enchantment effect, and the reason is the same for all four: <b>no
 * {@code post_attack} effect is handed the damage amount</b>. The dispatch gives an effect the victim and the
 * damage source, which is enough to set something alight and not enough to take a fraction of it. So these
 * live on the game bus, beside {@link AeBacklashHandler}, and their enchantment definitions carry no effects
 * component at all.
 *
 * <p><b>Two events, chosen for what is known at each.</b> {@code LivingDamageEvent.Post} is the first point
 * at which the damage actually dealt is final, which is what the three weapon powers take their fraction of.
 * {@code LivingDamageEvent.Pre} is after armour and effects but before health moves, which is the only point
 * at which "this hit would be fatal" is a true statement rather than a guess — judging it on the incoming
 * event would spend integrity saving a player their diamond was going to save anyway.
 *
 * <p>Stasis rolls in the damage-pre event, after ordinary mitigation. That is the first point where a
 * cooldown hit can be checked for a safe x1.5 result. The other powers roll in {@link AeBacklashHandler}.
 */
public final class AeNativePowerHandler {
    /**
     * Whether we are already inside a power's own damage, and the one piece of state this class keeps.
     *
     * <p>Echo hits the victim again and Arcing hits their neighbours, and every one of those blows comes back
     * through {@code LivingDamageEvent.Post}. Without this an Echo would echo, and a chain would chain from
     * every link it made — a single swing into a crowd would run until the stack gave out. Server thread
     * only, like everything else on this bus.
     */
    private static boolean insideOwnDamage;

    private AeNativePowerHandler() {}

    // Echo and Arcing intentionally use playerAttack sources to preserve kill credit. Other on-hit powers
    // therefore need this guard: the damage type alone cannot distinguish these repeats from a fresh swing.
    static boolean isInsideOwnDamage() {
        return insideOwnDamage;
    }

    /** Adds the power listeners to the game bus. Called once, from the mod constructor. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeNativePowerHandler::onDamageDealt);
        gameBus.addListener(AeNativePowerHandler::onDamageAboutToLand);
    }

    /**
     * Siphon, Echo and Arcing. The blow has landed and its size is final.
     *
     * <p>Read from the attacker's main hand rather than {@code getWeaponItem()} so that the item asked about
     * is the one {@code MAINHAND} in the definition promised — the two agree today, and a definition that
     * says where an enchantment works should be the thing deciding where it works.
     */
    private static void onDamageDealt(LivingDamageEvent.Post event) {
        if (insideOwnDamage || AeFrostbite.isInsideOwnDamage()) {
            return;
        }
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }

        LivingEntity victim = event.getEntity();
        ItemStack weapon = player.getMainHandItem();

        // What the victim actually lost, not what was aimed at them: a fraction of a blow that armour ate is
        // a heal for damage that never happened.
        float dealt = event.getHealthDamage();
        if (dealt <= 0.0F) {
            return;
        }

        int siphon = levelOf(weapon, AeEnchantments.SIPHON, level);
        if (siphon > 0) {
            player.heal(NativePowers.siphonHeal(siphon, dealt));
        }

        int echo = levelOf(weapon, AeEnchantments.ECHO, level);
        int arcing = levelOf(weapon, AeEnchantments.ARCING, level);
        if (echo <= 0 && arcing <= 0) {
            return;
        }

        insideOwnDamage = true;
        try {
            if (echo > 0) {
                strike(level, victim, player, NativePowers.echoDamage(echo, dealt));
            }
            if (arcing > 0) {
                for (LivingEntity chained : chainTargets(level, victim, player, NativePowers.arcTargets(arcing))) {
                    strike(level, chained, player, NativePowers.arcDamage(dealt));
                }
            }
        } finally {
            insideOwnDamage = false;
        }
    }

    /**
     * Stasis. The hit is about to land and its final size is known.
     *
     * <p>One chest item owns both the save and the cooldown. A ready funded save has no Stasis roll;
     * a cooldown roll is taken only after checking that its amplified result remains survivable.
     */
    private static void onDamageAboutToLand(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        ItemStack piece = player.getItemBySlot(EquipmentSlot.CHEST);
        int stasis = levelOf(piece, AeEnchantments.STASIS, level);
        if (stasis <= 0) {
            return;
        }
        boolean ready = NativePowers.stasisReady(now, piece.getOrDefault(AeDataComponents.STASIS_READY_AT.get(), 0L));
        float damage = event.getNewDamage();
        // LivingDamageEvent.Pre is after armour/enchantment reduction but before absorption hearts are used.
        float survivable = player.getHealth() + player.getAbsorptionAmount();
        if (ready) {
            if (!NativePowers.wouldBeFatal(survivable, damage)) {
                return;
            }
            // A funded ready save is never refused by Stasis's own backlash.
            AeIntegrityGrant.ensureFor(level.registryAccess(), piece);
            if (AeIntegrity.on(piece).map(pool -> pool.current() >= NativePowers.STASIS_INTEGRITY_COST)
                    .orElse(false)) {
                AeIntegrity.spend(piece, NativePowers.STASIS_INTEGRITY_COST);
                piece.set(AeDataComponents.STASIS_READY_AT.get(), now + NativePowers.stasisCooldownTicks(stasis));
                event.setNewDamage(0.0F);
            }
            return;
        }
        // LivingIncomingDamageEvent runs before armour mitigation; this hook has the mitigated result. Skip
        // unsafe amplification before rolling: a backlash must not spend integrity only to be discarded.
        if (!NativePowers.safeCooldownBacklash(survivable, damage)) {
            return;
        }
        var outcome = AeBacklashRoll.roll(level.registryAccess(), piece, BacklashAction.INCOMING_DAMAGE,
            AeBacklashDice.of(level), enchantment -> enchantment.is(AeEnchantments.STASIS));
        if (outcome.has(BacklashFlavour.STASIS_FAILED)) {
            event.setNewDamage(damage * NativePowers.STASIS_FAILURE_MULTIPLIER);
        }
    }

    /**
     * One power's blow, dealt by the player who caused it.
     *
     * <p>Clears the victim's invulnerability first. A mob that has just been hit is in ten ticks of
     * i-frames, and vanilla refuses a second hit inside them unless it is larger than the first — which an
     * echo, being a fraction, never is. Without this the enchantment would appear to do nothing at all, and
     * would appear to do nothing in exactly the case it was written for.
     */
    private static void strike(ServerLevel level, LivingEntity target, Player source, float amount) {
        if (amount <= 0.0F || target.isRemoved()) {
            return;
        }

        DamageSource damageSource = level.damageSources().playerAttack(source);
        target.invulnerableTime = 0;
        target.hurtServer(level, damageSource, amount);
    }

    /**
     * The mobs an arc reaches: the nearest ones to the mob it is leaving, excluding that mob and the player.
     *
     * <p>Nearest first rather than whatever order the level happened to return, so that a chain of two into a
     * crowd of six is the same two every time. An arc that picked at random would be impossible to aim and
     * impossible to test.
     */
    private static List<LivingEntity> chainTargets(ServerLevel level, LivingEntity from, Player player, int count) {
        if (count <= 0) {
            return List.of();
        }

        AABB reach = from.getBoundingBox().inflate(NativePowers.ARC_RANGE);
        return level.getEntitiesOfClass(LivingEntity.class, reach,
                other -> other != from && other != player && other.isAlive() && !other.isSpectator())
            .stream()
            .sorted(Comparator.comparingDouble(other -> other.distanceToSqr(from)))
            .limit(count)
            .toList();
    }

    /**
     * What level of one of ours this stack carries, or zero.
     *
     * <p>Reads {@code DataComponents.ENCHANTMENTS} directly for the same reason the roll does:
     * {@code getEnchantmentsForCrafting} routes an enchanted book to its stored enchantments, and a book in a
     * hand is cargo rather than a weapon.
     */
    private static int levelOf(ItemStack stack, net.minecraft.resources.ResourceKey<Enchantment> key,
                               ServerLevel level) {
        if (stack.isEmpty()) {
            return 0;
        }

        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (enchantments.isEmpty()) {
            return 0;
        }

        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key)
            .map(enchantments::getLevel)
            .orElse(0);
    }
}
