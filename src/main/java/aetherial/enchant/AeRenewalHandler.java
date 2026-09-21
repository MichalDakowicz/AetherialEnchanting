package aetherial.enchant;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import aetherial.essence.AeEssence;
import aetherial.integrity.AeIntegrity;
import aetherial.integrity.Integrity;

/**
 * Renewal, section 9's passive integrity repair, done to items a player is carrying.
 *
 * <p><b>Mending's analogue, and the parallel is the whole design.</b> Mending repairs durability from
 * experience; this repairs integrity from essence. A player already knows the shape, and it gives the essence
 * pool the second job section 9 says it should have — until now essence was earned and had nothing to be spent
 * on, because the rituals that will spend it are not built.
 *
 * <p><b>It is not the stabiliser</b>, and the two are deliberately separate enchantments competing for the
 * same slots: one stops the pool draining, this one fills it back up. A player should be able to take either,
 * or spend two slots and have both.
 *
 * <p><b>Why a tick listener rather than an enchantment effect.</b> The same reason the four native powers are
 * here (see {@link AeNativePowerHandler}): there is no data-driven effect that fires on a tick and can read a
 * mod's own data component, and the thing being restored — {@code aetherial:integrity} — is ours. A
 * {@code post_attack} or {@code damage_item} effect would tie repair to using the item, which is precisely
 * what Renewal is not: the spec's word is <i>passive</i>.
 *
 * <p><b>Equipped items only</b>, which is the one place this knowingly departs from where the enchantment may
 * be <i>placed</i>. The definition allows Renewal on anything with durability, because refusing to let a
 * player put it on a spare sword would be a rule with no reason behind it; but repairing every enchanted item
 * in a double chest of gear would mean scanning an inventory every repair tick, and — worse — it would make
 * integrity something a player fixes by owning enough backpacks. Mending draws the same line for the same
 * reason, so a player arrives already expecting it.
 */
public final class AeRenewalHandler {
    private AeRenewalHandler() {}

    /** Adds the repair listener to the game bus. Called once, from the mod constructor. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeRenewalHandler::onPlayerTick);
    }

    /**
     * One repair tick for one player.
     *
     * <p>{@code Post} rather than {@code Pre}: nothing here depends on the timing within the tick, and Post is
     * the half that runs after the player's own work, so an item repaired here is repaired after whatever the
     * player did with it this tick rather than before.
     *
     * <p>The clock is checked <b>before</b> anything is read off the player, because this runs twenty times a
     * second for every player on the server and the overwhelmingly common case is that it does nothing. The
     * {@code ServerPlayer} test comes first only because it is cheaper still and because it is what makes the
     * rest of this method server-side by construction rather than by a comment.
     */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!RenewalRepair.isRepairTick(level.getGameTime())) {
            return;
        }

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            repair(player, level, player.getItemBySlot(slot));
        }
    }

    /**
     * Restores what this item is owed, and charges for exactly that.
     *
     * <p><b>The balance is read fresh for every item</b>, inside the loop rather than once outside it. A
     * player wearing four Renewal pieces on an empty-ish bank would otherwise have each piece measured against
     * the same starting figure and the last of them would repair on essence the first had already spent —
     * overdrawing the pool by up to three items' worth per tick. Re-reading costs an attachment lookup and
     * removes the bug by construction.
     *
     * <p><b>Nothing is restored until the essence is actually gone.</b> {@link AeEssence#spend} answers whether
     * it could pay, and a refusal leaves the item alone — the alternative ordering, repair then charge, hands
     * out a free point every time the two disagree.
     */
    private static void repair(ServerPlayer player, ServerLevel level, ItemStack stack) {
        int renewal = levelOf(stack, AeEnchantments.RENEWAL, level);
        if (renewal <= 0) {
            return;
        }

        Integrity pool = AeIntegrity.on(stack).orElse(null);
        if (pool == null || pool.isFull()) {
            return;
        }

        int points = RenewalRepair.pointsFor(renewal, pool.missing(), AeEssence.balance(player));
        if (points <= 0) {
            return;
        }

        if (AeEssence.spend(player, RenewalRepair.essenceFor(points))) {
            AeIntegrity.refill(stack, points);
        }
    }

    /**
     * What level of {@code key} this stack carries, or zero.
     *
     * <p>A copy of {@link AeNativePowerHandler}'s helper rather than a shared one, and that is a judgement
     * rather than an oversight: the two classes are otherwise unrelated, and a {@code BacklashUtils} holding
     * one four-line method is the kind of shared home that collects everything else later. If a third caller
     * appears, that is the moment to move it.
     */
    private static int levelOf(ItemStack stack, ResourceKey<Enchantment> key, ServerLevel level) {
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
