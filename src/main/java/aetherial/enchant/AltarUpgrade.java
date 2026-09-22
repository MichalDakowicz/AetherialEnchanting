package aetherial.enchant;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * The altar's answer to "will you raise this, here?" — gathered from the world and decided by
 * {@link UpgradeVerdict}.
 *
 * <p>This is the first thing in the mod that reads a {@link RoomSurvey} for anything, which is what turns the
 * altar's block entity from a cache nobody asked into a gate. Section 14's rule is the reason: <b>anything that
 * can backlash needs a Brazier to create or apply</b>, and that is a fact about the room rather than about the
 * item, so it cannot be answered anywhere the survey is not.
 *
 * <p><b>It decides, and it does not charge or write.</b> {@link OverCapWriter} writes; the cost is not built at
 * all. Keeping the three apart is what lets a GUI ask "would this work" on every click without a transaction,
 * and it is the same split {@link AeBacklashRoll} and {@link BacklashEffects} already use.
 *
 * <p><b>The check is deliberately repeated rather than trusted.</b> {@code OverCapWriter.raiseOneLevel} runs its
 * own eligibility test and returns {@code false} rather than trusting a caller — and this class does not make
 * that redundant, because the two answer different questions at different times. This one answers a GUI before
 * anything happens; that one is the last line in front of a component write, on a server, after a cost may
 * already have been taken. A write path that trusted a check made several ticks and one network round trip
 * earlier is the shape of every duplication exploit ever shipped.
 *
 * <h2>What is not here</h2>
 *
 * <p><b>The cost.</b> The cellar thought this belongs to says the altar takes a tome and XP and that the cost
 * rises each step; the tome item does not exist, the essence pool does not exist, and still-open 28 — the
 * per-enchantment threshold past which the altar demands different reagents — has no answer. A cost function
 * invented here would be three guesses wearing a signature.
 *
 * <p><b>The widening and coexistence gates.</b> {@code AeWidenings.canPlace} and
 * {@code AeCoexistence.canCoexist} are still unreached, and correctly so: both are about <i>applying</i> an
 * enchantment an item does not have, which is the injection operation of sections 4 and 5. Raising a level
 * cannot change what the item carries or what it sits beside, so asking either here would be a check that can
 * never fail — and a check that can never fail is one nobody maintains.
 */
public final class AltarUpgrade {
    private AltarUpgrade() {}

    /**
     * Whether the altar in this room will raise {@code enchantment} on {@code stack} by one level.
     *
     * @param room the survey from the altar's block entity. Pass the room the player is actually standing in;
     *             a caller that has no survey has no business answering section 14's Brazier rule.
     */
    public static UpgradeVerdict check(RegistryAccess access, ItemStack stack, Holder<Enchantment> enchantment,
                                       RoomSurvey room) {
        boolean storable = EnchantmentHelper.canStoreEnchantments(stack);

        // Guarded, because getEnchantmentsForCrafting on a stack that cannot hold enchantments is a question
        // with no meaning, and the verdict below only needs the level once it knows the stack can carry one.
        int current = storable ? EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment) : 0;

        int vanillaMax = enchantment.value().getMaxLevel();

        // The raised level, not the current one. Section 14 gates *creating* something dangerous, and the
        // level that matters is therefore the one this operation would produce -- an enchantment sitting safely
        // at its vanilla cap becomes over-cap, and so becomes able to backlash, by exactly this operation.
        boolean raisedCanBacklash = AeBacklash.canBacklash(access, enchantment, current + 1);

        return UpgradeVerdict.of(
            storable,
            current,
            vanillaMax,
            AeCeilings.ceilingFor(access, enchantment),
            raisedCanBacklash,
            room.has(ComponentRole.BRAZIER),
            // Two questions about the same blocks, and both are asked. has() is presence, which is section 14's
            // refill rule; steps() is the dimmed power curve, which is its depth rule. A walled-in Brazier
            // answers the first and barely answers the second, and that gap is the room's architecture having
            // a price -- exactly what the structure panel exists to make visible.
            room.steps(ComponentRole.BRAZIER));
    }
}
