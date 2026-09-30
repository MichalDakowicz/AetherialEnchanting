package aetherial.enchant;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * What level of one enchantment a held tool carries.
 *
 * <p>Reads {@link DataComponents#ENCHANTMENTS} directly, for the same reason {@link AeBacklashRoll} does:
 * {@code getEnchantmentsForCrafting} routes an enchanted book to {@code STORED_ENCHANTMENTS}, and a book in a
 * player's hand is cargo rather than a tool. The farming enchantments are the first to share this rather than
 * carry a private copy each; {@link AeUtilityHandler}, {@link AeNativePowerHandler} and {@link AeRenewalHandler}
 * still hold theirs, left alone because folding them in is a refactor with nothing to test it against.
 */
public final class AeEnchantmentLevels {
    private AeEnchantmentLevels() {}

    /** The level on this stack, or zero when it is empty, unenchanted, or the enchantment is not registered. */
    public static int of(ServerLevel level, ItemStack stack, ResourceKey<Enchantment> enchantment) {
        if (stack.isEmpty()) {
            return 0;
        }

        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (enchantments.isEmpty()) {
            return 0;
        }

        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(enchantment)
            .map(enchantments::getLevel)
            .orElse(0);
    }
}
