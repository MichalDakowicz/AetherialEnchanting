package aetherial.enchant;

import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.GrindstoneEvent;

import aetherial.AetherialEnchanting;

/**
 * Makes a grindstone pay more for what it strips. The rates are {@link GrindstoneXp}'s; this reads the two
 * input stacks and asks it.
 *
 * <p><b>{@code OnTakeItem}, not {@code OnPlaceItem}.</b> The payout is decided at the moment the output is
 * taken: {@code CommonHooks.onGrindstoneTake} rolls vanilla's amount, hands it to this event as
 * {@link GrindstoneEvent.OnTakeItem#getXp}, and awards whatever the event holds when the listeners are done.
 * {@code OnPlaceItem} fires when the inputs change and can set an amount too, but that would fix the payout at
 * placement, before the player has committed to anything, and would leave us rolling vanilla's random half
 * ourselves. The grindstone screen shows no amount, so there is no display to keep in step with either.
 *
 * <p><b>The event's amount is vanilla's roll, not a sentinel.</b> The javadoc on {@code GrindstoneEvent} says
 * the amount is {@code -1} unless set, which is true of the {@code OnPlaceItem} it was written for and false
 * here: {@code onGrindstoneTake} applies the menu's own {@code getExperienceAmount} before posting. Scaling that
 * number is why this can be one small listener instead of a reimplementation of the formula.
 *
 * <p><b>Registered on the game bus with no ordering requirement.</b> {@link AePhantomMantleWorkstations}
 * cancels the same event for a bonded chestplate; a cancelled event does not reach a listener that did not ask
 * for cancelled events, and a bonded piece paying nothing because it was never ground is the right answer
 * whichever runs first.
 */
public final class AeGrindstoneHandler {
    private AeGrindstoneHandler() {}

    public static void register(IEventBus bus) {
        bus.addListener(AeGrindstoneHandler::onTake);
    }

    private static void onTake(GrindstoneEvent.OnTakeItem event) {
        Totals totals = new Totals();
        totals.add(event.getTopItem());
        totals.add(event.getBottomItem());
        event.setXp(GrindstoneXp.scale(event.getXp(), totals.vanilla, totals.weighted));
    }

    /** What vanilla counted across both inputs, and what {@link GrindstoneXp} counts the same enchantments as. */
    private static final class Totals {
        private long vanilla;
        private double weighted;

        /**
         * Adds one stack's non-curse enchantments.
         *
         * <p>Read through {@code getEnchantmentsForCrafting}, which is what vanilla's own sum reads: it routes
         * an enchanted book to its stored enchantments, and a book on a grindstone is the commonest input there
         * is. Reading the plain enchantments component here would pay nothing for a book and boosted rates for
         * everything else, which is a worse bug than either rate being wrong.
         */
        private void add(ItemStack stack) {
            ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
            for (Holder<Enchantment> enchantment : enchantments.keySet()) {
                // Vanilla pays nothing for a curse and neither do we; see GrindstoneXp.BASE_MULTIPLIER.
                if (enchantment.is(EnchantmentTags.CURSE)) {
                    continue;
                }
                int level = enchantments.getLevel(enchantment);
                Enchantment value = enchantment.value();
                int cost = value.getMinCost(level);
                int costAtCap = value.getMinCost(Math.min(level, value.getMaxLevel()));
                this.vanilla += cost;
                this.weighted += GrindstoneXp.weightedCost(cost, costAtCap, isOwn(enchantment));
            }
        }
    }

    /** The same namespace test {@code AeExtraction.Candidate.aetherialTier} makes; a datapack's are not ours. */
    private static boolean isOwn(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey()
            .map(key -> AetherialEnchanting.MOD_ID.equals(key.identifier().getNamespace()))
            .orElse(false);
    }
}
