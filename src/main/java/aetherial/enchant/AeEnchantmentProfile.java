package aetherial.enchant;

import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;

/** Registry-aware bridge for the reviewed category, carrier, and actual ordinary-table access. */
public final class AeEnchantmentProfile {
    private AeEnchantmentProfile() {}

    public static boolean isAetherial(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(key -> EnchantmentProfile.isAetherial(
            key.identifier().getNamespace(), key.identifier().getPath())).orElse(false);
    }

    public static boolean isRune(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(key -> EnchantmentProfile.isRune(
            key.identifier().getNamespace(), key.identifier().getPath())).orElse(false);
    }

    public static boolean isOrdinaryAccess(Holder<Enchantment> enchantment) {
        return enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE);
    }
}
