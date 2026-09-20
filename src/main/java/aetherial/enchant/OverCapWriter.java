package aetherial.enchant;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Pushes one enchantment on one stack up one level.
 *
 * <p>This is the whole of the "extended levels" mechanism, and it is this small on purpose. The level is
 * written straight to the item's enchantment component, because the storage layer does not enforce
 * {@code max_level} — it clamps to 255 and nothing else, and {@code max_level} governs only the generation
 * paths (enchanting table, loot, anvil), which this is not. So <b>no vanilla enchantment file is overridden
 * and no parallel registry entry exists</b>, which is what makes the mod compatible with every other
 * enchantment mod by construction. Section 36 of the workspace API notes carries the proof.
 *
 * <p>Vanilla's own effect values keep scaling past the cap on their own, because they are {@code LevelBasedValue}
 * — an unbounded {@code float calculate(int level)}. Which enchantments that is actually true of is section 37
 * of the same notes, and it is not all of them.
 *
 * <p>Server side only. The caller is expected to have taken payment already; this method knows nothing about
 * tomes, XP or essence, and refusing here after a cost has been charged would be a bug in the caller.
 */
public final class OverCapWriter {
    private OverCapWriter() {}

    /**
     * Raises {@code enchantment} on {@code stack} by one level, if the altar's rules allow it.
     *
     * @return {@code true} when the stack was changed. {@code false} means nothing was written and nothing
     *         should be charged — the enchantment is absent, is below its vanilla cap, or is already at its
     *         declared ceiling.
     */
    public static boolean raiseOneLevel(RegistryAccess access, ItemStack stack, Holder<Enchantment> enchantment) {
        // Guard, not an optimisation. EnchantmentHelper.updateEnchantments returns EMPTY and writes nothing at
        // all when the stack has no enchantment component -- it reads the component first and bails on null --
        // so without this check an unenchanted item would report success having silently done nothing. That is
        // exactly the failure that costs a test round to find.
        if (!EnchantmentHelper.canStoreEnchantments(stack)) {
            return false;
        }

        int current = EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment);
        if (current <= 0) {
            return false;
        }

        int vanillaMax = enchantment.value().getMaxLevel();
        int ceiling = AeCeilings.ceilingFor(access, enchantment);
        if (!OverCap.isAltarEligible(current, vanillaMax, ceiling)) {
            return false;
        }

        int raised = current + 1;

        // set, not upgrade: upgrade merges with Integer::max, which would quietly do nothing if the level ever
        // arrived here lower than what is on the stack. set makes a disagreement visible instead of absorbing
        // it, and we have already established the level we mean.
        EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(enchantment, raised));

        // Unbreaking alone, and only at the top of its ladder: reaching the ceiling writes vanilla's own
        // unbreakable component and repairs the item, because vanilla's curve never actually gets there (§37,
        // and section 7 of the spec). Keyed on the enchantment rather than on every enchantment reaching its
        // ceiling -- Sharpness VII must not make a sword unbreakable -- and on the declared ceiling rather than
        // on the literal ten, so a datapack that stops Unbreaking at VIII means VIII to be the level that
        // delivers on the name.
        if (enchantment.is(Enchantments.UNBREAKING) && UnbreakableSeal.sealsAt(raised, vanillaMax, ceiling)) {
            AeUnbreakable.seal(stack);
        }

        return true;
    }
}
