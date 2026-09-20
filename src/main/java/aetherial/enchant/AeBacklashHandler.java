package aetherial.enchant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * Where a backlash actually happens to somebody: the four uses section 7's table attaches to.
 *
 * <p>Each listener does the same three things in the same order — roll the item for <i>this</i> action, cancel
 * the action if anything fired, then apply what fired. The order matters: cancelling before applying means a
 * consequence can never be the thing that un-cancels an action, and applying after means a consequence sees a
 * world in which the action did not happen.
 *
 * <p><b>Listeners are added explicitly rather than by annotation</b>, matching the workspace's other mod. It
 * costs four lines and buys a single place to read what this mod listens to.
 *
 * <p><b>26.2 note:</b> the block-break hook is {@code net.neoforged.neoforge.event.level.block.BreakBlockEvent}.
 * {@code BlockEvent.BreakEvent}, which every 1.21-era guide names, does not exist at this version — see
 * {@code docs/API-NOTES-26.2.md}.
 *
 * <h2>What is not built</h2>
 *
 * <p><b>Thorns' backlash is half-built, and knowingly so.</b> Section 7 says the thorns turn inward; at present
 * the wearer takes the damage <em>and vanilla still fires the outgoing thorns at the attacker</em>, so they go
 * both ways rather than inward. Suppressing vanilla's half needs a mixin on
 * {@code EnchantmentHelper.doPostAttackEffectsWithItemSource} — the effect is data-driven from the
 * enchantment's {@code post_attack} component and there is no event between the roll and it — plus a way to
 * carry "this hit's Thorns backlashed" from {@link LivingIncomingDamageEvent} to that call. Until that exists
 * this row of the table is not true, and it is written here rather than left to be discovered in play.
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
            AeBacklashRoll.roll(level.registryAccess(), weapon, BacklashAction.MELEE_ATTACK, level.getRandom());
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
            AeBacklashRoll.roll(level.registryAccess(), tool, BacklashAction.BLOCK_BREAK, level.getRandom());
        if (!outcome.fizzles()) {
            return;
        }

        event.setCanceled(true);
        BacklashEffects.slip(player, tool);
        for (AeBacklashRoll.Firing firing : outcome.firings()) {
            BacklashEffects.apply(level, player, firing, tool, null);
        }
    }

    /** Power and Punch. The bow misfires and the arrow is consumed. */
    private static void onArrowLoose(ArrowLooseEvent event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        ItemStack bow = event.getBow();
        AeBacklashRoll.Outcome outcome =
            AeBacklashRoll.roll(level.registryAccess(), bow, BacklashAction.PROJECTILE_LOOSE, level.getRandom());
        if (!outcome.fizzles()) {
            return;
        }

        event.setCanceled(true);

        // The arrow is eaten, which is the half of section 7's row the cancellation does not cover -- a
        // cancelled loose leaves the ammo in the quiver, and a misfire that costs nothing is not a misfire.
        // Creative is exempt because its ammo is not a resource, so consuming it would be a no-op that only
        // confused whoever read this next.
        if (!player.getAbilities().instabuild) {
            ItemStack ammo = player.getProjectile(bow);
            if (!ammo.isEmpty()) {
                ammo.shrink(1);
            }
        }

        for (AeBacklashRoll.Firing firing : outcome.firings()) {
            BacklashEffects.apply(level, player, firing, bow, null);
        }
    }

    /**
     * Protection and Thorns. The one action the player does not choose.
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

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) {
                continue;
            }

            ItemStack piece = player.getItemBySlot(slot);
            AeBacklashRoll.Outcome outcome =
                AeBacklashRoll.roll(level.registryAccess(), piece, BacklashAction.INCOMING_DAMAGE, level.getRandom());
            if (!outcome.fizzles()) {
                continue;
            }

            if (outcome.has(BacklashFlavour.UNREDUCED_HIT)) {
                // Zeroing the enchantment reduction rather than the armour reduction: the plate still works,
                // the enchantment on it does not. That is what "the incoming hit lands unreduced" means for an
                // enchantment-shaped backlash, and it leaves a player in diamond still in diamond.
                event.addReductionModifier(DamageContainer.Reduction.ENCHANTMENTS, (container, reduction) -> 0.0F);
            }

            if (outcome.has(BacklashFlavour.THORNS_INWARD)) {
                // Added to the incoming hit rather than dealt as a second one, so it cannot trigger another
                // pass through this handler. See the class javadoc: vanilla's outgoing thorns is not yet
                // suppressed, so this row of section 7's table is half true.
                event.setAmount(event.getAmount() + BacklashEffects.THORNS_INWARD_DAMAGE);
            }
        }
    }
}
