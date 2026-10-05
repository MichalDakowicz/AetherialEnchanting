package aetherial.enchant;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import aetherial.registry.AeDataComponents;

/**
 * Where a backlash actually happens to somebody: the four uses section 7's table attaches to.
 *
 * <p>Each listener rolls the item for <i>this</i> action, then applies what fired. Most firings cancel that
 * action before applying their consequence. Aim Assist is the exception: its arrow still fires off course.
 * Power, Punch or Unbreaking firing on the same shot still cancels it normally.
 *
 * <p><b>Listeners are added explicitly rather than by annotation</b>, matching the workspace's other mod. It
 * costs four lines and buys a single place to read what this mod listens to.
 *
 * <p><b>26.2 note:</b> the block-break hook is {@code net.neoforged.neoforge.event.level.block.BreakBlockEvent}.
 * {@code BlockEvent.BreakEvent}, which every 1.21-era guide names, does not exist at this version — see
 * {@code docs/API-NOTES-26.2.md}.
 *
 * <p><b>Thorns is the one row that needs a second half.</b> Every other consequence is something this handler
 * does; Thorns' is also something vanilla must stop doing, because the retaliation it fires from the same
 * piece a moment later would otherwise make "the thorns turn inward" mean "the thorns go both ways". That
 * half is {@link AeThornsSuppression}, armed here and read by a mixin — the two are joined by the victim and
 * the tick, and by nothing else the game offers.
 */
public final class AeBacklashHandler {
    private AeBacklashHandler() {}

    /** Adds every backlash listener to the game bus. Called once, from the mod constructor. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeBacklashHandler::onAttack);
        gameBus.addListener(AeBacklashHandler::onBreakBlock);
        gameBus.addListener(AeBacklashHandler::onArrowLoose);
        gameBus.addListener(AeBacklashHandler::onIncomingDamage);
    }

    /** Sharpness, Smite, Bane of Arthropods, Fire Aspect, Knockback and Looting. The swing deals no damage. */
    private static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        ItemStack weapon = player.getMainHandItem();
        AeBacklashRoll.Outcome outcome =
            AeBacklashRoll.roll(level.registryAccess(), weapon, BacklashAction.MELEE_ATTACK, AeBacklashDice.of(level));
        if (!outcome.fizzles()) {
            return;
        }

        event.setCanceled(true);
        LivingEntity victim = event.getTarget() instanceof LivingEntity living ? living : null;
        for (AeBacklashRoll.Firing firing : outcome.firings()) {
            BacklashEffects.apply(level, player, firing, weapon, victim);
        }
    }

    /**
     * Efficiency and Fortune. <b>The tool slips.</b>
     *
     * <p>The block survives with its mining progress lost, and the tool goes on a brief cooldown. That is the
     * user's own settlement of a genuine contradiction: section 8 says a backlash means the block does not
     * break, while section 7's Fortune row said the drop was consumed — which only makes sense if the block
     * <i>does</i> break. A slip keeps section 8's sentence true and costs the player tempo, which is the
     * currency section 8 already chose, rather than deleting the ore they were mining for.
     */
    private static void onBreakBlock(BreakBlockEvent event) {
        Player player = event.getPlayer();
        if (player == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        ItemStack tool = player.getMainHandItem();
        AeBacklashRoll.Outcome outcome =
            AeBacklashRoll.roll(level.registryAccess(), tool, BacklashAction.BLOCK_BREAK, AeBacklashDice.of(level));
        if (!outcome.fizzles()) {
            return;
        }

        event.setCanceled(true);
        boolean efficiencyOnly = outcome.firings().stream()
            .allMatch(firing -> firing.flavour() == BacklashFlavour.MINING_FATIGUE);
        BacklashEffects.slip(level, player, tool,
            efficiencyOnly ? BacklashEffects.FATIGUE_TICKS : BacklashEffects.SLIP_FATIGUE_TICKS);
        for (AeBacklashRoll.Firing firing : outcome.firings()) {
            BacklashEffects.apply(level, player, firing, tool, null);
        }
    }

    /** Projectile backlash: misfires cancel the shot; Aim Assist alone only withholds its lock. */
    private static void onArrowLoose(ArrowLooseEvent event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        ItemStack bow = event.getBow();
        // The event carries the actual firing stack, before AbstractArrow copies it. Mark Ricochet here
        // so two component-identical bows in opposite hands cannot be confused at projectile spawn.
        AeRicochet.markFiringWeapon(level, bow);
        ChargedProjectiles charged = bow.get(DataComponents.CHARGED_PROJECTILES);
        boolean fireworkOnly = bow.getItem() instanceof CrossbowItem && charged != null && !charged.isEmpty()
            && charged.itemCopies().stream().allMatch(projectile -> projectile.is(Items.FIREWORK_ROCKET));
        AeBacklashRoll.Outcome outcome =
            AeBacklashRoll.roll(level.registryAccess(), bow, BacklashAction.PROJECTILE_LOOSE,
                AeBacklashDice.of(level), enchantment -> !fireworkOnly || !enchantment.is(AeEnchantments.AIM_ASSIST));
        boolean offCourse = outcome.has(BacklashFlavour.AIM_ASSIST_LOST);
        AeAimAssistShot.record(player, level.getGameTime(), offCourse,
            offCourse ? (level.getRandom().nextDouble() * 60.0 - 30.0) : 0.0,
            offCourse ? (level.getRandom().nextDouble() * 30.0 - 15.0) : 0.0);
        if (!outcome.fizzles()) {
            return;
        }

        boolean misfire = outcome.firings().stream()
            .anyMatch(firing -> firing.flavour() != BacklashFlavour.AIM_ASSIST_LOST);
        if (misfire) {
            event.setCanceled(true);

            // The arrow is eaten only when the shot itself misfires. Aim Assist's off-course shot still fires.
            if (!player.getAbilities().instabuild) {
                ItemStack ammo = player.getProjectile(bow);
                if (!ammo.isEmpty()) {
                    ammo.shrink(1);
                }
            }
        }

        for (AeBacklashRoll.Firing firing : outcome.firings()) {
            BacklashEffects.apply(level, player, firing, bow, null);
        }
    }

    /**
     * Protection, Thorns and Vision. The one action the player does not choose.
     *
     * <p>Rolled <b>per armour piece</b>, because that is where the enchantment and the integrity pool both sit.
     * A player in four borrowed pieces is four rolls, which is the same rule as an item carrying two borrowed
     * enchantments: more borrowed power, more exposure.
     *
     * <p>Nothing here cancels the event. "Fizzle" for an incoming hit means the item's protective effect does
     * not fire — the hit is the thing that went through — so cancelling would hand the player immunity as a
     * punishment.
     */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        // Stasis rolls after mitigation in AeNativePowerHandler. This event must not charge it before the
        // safety result is known.

        // Collected across all four slots and armed once at the end, rather than armed as each piece rolls.
        // Arming is a replace, not an add -- that is what makes the last hit's decision stop being true -- so
        // arming inside the loop would leave only the last piece suppressed and let the others retaliate.
        List<AeThornsSuppression.Piece> inward = new ArrayList<>();

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) {
                continue;
            }

            ItemStack piece = player.getItemBySlot(slot);
            AeBacklashRoll.Outcome outcome = AeBacklashRoll.roll(
                level.registryAccess(), piece, BacklashAction.INCOMING_DAMAGE, AeBacklashDice.of(level),
                enchantment -> !enchantment.is(AeEnchantments.STASIS));
            if (!outcome.fizzles()) {
                continue;
            }

            if (outcome.has(BacklashFlavour.UNREDUCED_HIT)) {
                // Zeroing the enchantment reduction rather than the armour reduction: the plate still works,
                // the enchantment on it does not. That is what "the incoming hit lands unreduced" means for an
                // enchantment-shaped backlash, and it leaves a player in diamond still in diamond.
                event.addReductionModifier(DamageContainer.Reduction.ENCHANTMENTS, (container, reduction) -> 0.0F);
            }

            if (outcome.has(BacklashFlavour.VISION_BLACKOUT)) {
                // Store the consequence on the firing helmet so its synced item state can drive client rendering
                // without a potion effect or another packet path.
                piece.set(AeDataComponents.VISION_BLACKOUT_UNTIL.get(), VisionSight.blackoutExpiry(level.getGameTime()));
            }

            if (outcome.has(BacklashFlavour.THORNS_INWARD)) {
                // Added to the incoming hit rather than dealt as a second one, so it cannot trigger another
                // pass through this handler.
                event.setAmount(event.getAmount() + BacklashEffects.THORNS_INWARD_DAMAGE);

                // The other half of the row: this piece must not also retaliate. Recorded per firing rather
                // than per piece because the suppression names an enchantment, and only the enchantment that
                // backlashed may lose its effect.
                for (AeBacklashRoll.Firing firing : outcome.firings()) {
                    if (firing.flavour() == BacklashFlavour.THORNS_INWARD) {
                        inward.add(new AeThornsSuppression.Piece(piece, firing.enchantment()));
                    }
                }
            }
        }

        // Unconditional, and an empty list is the ordinary case: it is how the previous hit's suppression
        // stops being true. Two hits on the same player in one tick are not rare, and the tick check inside
        // the window cannot separate them.
        AeThornsSuppression.arm(player, level.getGameTime(), inward);
    }
}
