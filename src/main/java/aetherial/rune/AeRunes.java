package aetherial.rune;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.registry.AeItems;

/** Physical rune transport, sharing one approved calcite-and-amethyst texture until glyphs are reviewed. */
public final class AeRunes {
    private AeRunes() {}

    public static boolean isRune(ItemStack stack) {
        return stack.is(AeItems.RUNE.get());
    }

    public static boolean isBlank(ItemStack stack) {
        return isRune(stack) && enchantments(stack).isEmpty()
            && !stack.has(aetherial.registry.AeDataComponents.PHANTOM_GLIDER_WEAR);
    }

    public static ItemEnchantments enchantments(ItemStack stack) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack);
    }

    public static boolean isPrepared(ItemStack stack) {
        ItemEnchantments carried = enchantments(stack);
        if (!isRune(stack) || stack.getCount() != 1 || carried.size() != 1) return false;
        Holder<Enchantment> only = carried.keySet().iterator().next();
        return AeEnchantmentProfile.isRune(only)
            && (!only.is(AeEnchantments.PHANTOM_MANTLE)
                || stack.has(aetherial.registry.AeDataComponents.PHANTOM_GLIDER_WEAR));
    }

    public static ItemStack create(Holder<Enchantment> enchantment, int level) {
        if (!AeEnchantmentProfile.isRune(enchantment) || level < 1 || level > 255) {
            throw new IllegalArgumentException("invalid rune power or level");
        }
        ItemStack rune = new ItemStack(AeItems.RUNE.get());
        rune.set(DataComponents.MAX_STACK_SIZE, 1);
        rune.enchant(enchantment, level);
        return rune;
    }

    /** Extraction and found carriers have already paid for their power; no artifact is returned or charged. */
    public static ItemStack carrier(Holder<Enchantment> enchantment, int level) {
        return AeEnchantmentProfile.isRune(enchantment) ? create(enchantment, level)
            : EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, level));
    }

    /** Legacy single-power books can be converted once without losing their physical wing wear. */
    public static ItemStack convertLegacy(ItemStack book) {
        ItemEnchantments carried = enchantments(book);
        if (!book.is(Items.ENCHANTED_BOOK) || carried.size() != 1) return ItemStack.EMPTY;
        Holder<Enchantment> only = carried.keySet().iterator().next();
        if (!AeEnchantmentProfile.isRune(only)) return ItemStack.EMPTY;
        if (only.is(AeEnchantments.PHANTOM_MANTLE)
                && !book.has(aetherial.registry.AeDataComponents.PHANTOM_GLIDER_WEAR)) return ItemStack.EMPTY;
        ItemStack rune = create(only, carried.getLevel(only));
        if (only.is(AeEnchantments.PHANTOM_MANTLE)) AePhantomMantle.bind(rune, AePhantomMantle.wear(book));
        if (book.has(DataComponents.CUSTOM_NAME)) rune.set(DataComponents.CUSTOM_NAME, book.get(DataComponents.CUSTOM_NAME));
        return rune;
    }
}
