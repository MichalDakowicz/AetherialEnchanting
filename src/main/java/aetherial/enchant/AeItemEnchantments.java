package aetherial.enchant;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Writing an item's enchantments back after some came off, and asking whether an item can hold any at all.
 *
 * <p><b>This exists because the altar broke items it had emptied.</b> Extraction, the over-cap ritual and curse
 * removal all used to end with {@code stack.remove(ENCHANTMENTS)} once the last enchantment was gone, on the belief
 * that "no component" read as unenchanted where an empty one did not. At 26.2 that is backwards: every item's
 * <i>prototype</i> already carries an empty {@code ENCHANTMENTS}, so {@code remove} does not return the item to
 * normal — it writes a <b>removal marker</b> into the patch ({@code "!minecraft:enchantments": {}} in the save).
 * {@code EnchantmentHelper.canStoreEnchantments} is {@code has(...)}, and answers false for a marked item, so a sword
 * the altar had stripped could never be inscribed again: the Inscription page listed nothing for it, and the verdict
 * refused it as {@code CANNOT_HOLD_ENCHANTMENTS}. Found from a player report and the marker in their save.
 *
 * <p>{@code PatchedDataComponentMap.set} drops the patch entry when the value equals the prototype's, so writing
 * the empty set back is what actually restores the item — and it is what vanilla's grindstone does, through
 * {@code EnchantmentHelper.setEnchantments}. Glint and the tooltip read the enchantments' emptiness, not the
 * component's presence, so nothing about an empty item's look depended on the marker.
 */
public final class AeItemEnchantments {
    private AeItemEnchantments() {}

    /** Writes what is left on the item, empty or not, without ever leaving a removal marker. */
    public static void replace(ItemStack stack, ItemEnchantments left) {
        EnchantmentHelper.setEnchantments(stack, left);
    }

    /**
     * Whether this item can carry enchantments.
     *
     * <p>{@code canStoreEnchantments}, <b>or</b> the item's own prototype says it can. The second half is what lets an
     * item the old extraction marked be inscribed again — and inscribing it writes the component back, which clears
     * the marker for good.
     */
    public static boolean canHold(ItemStack stack) {
        if (EnchantmentHelper.canStoreEnchantments(stack)) {
            return true;
        }
        DataComponentType<ItemEnchantments> type = stack.is(Items.ENCHANTED_BOOK)
            ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS;
        return stack.getPrototype().has(type);
    }
}
