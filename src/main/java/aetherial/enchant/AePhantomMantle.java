package aetherial.enchant;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import aetherial.registry.AeDataComponents;

/** The physical elytra bound into one chestplate, represented by its separate wear on the stack. */
public final class AePhantomMantle {
    public static final int MAX_DAMAGE = new ItemStack(Items.ELYTRA).getMaxDamage();

    private AePhantomMantle() {}

    public static boolean isMantle(RegistryAccess access, ItemStack stack) {
        Holder<Enchantment> enchantment = access.lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.PHANTOM_MANTLE);
        return stack.has(AeDataComponents.PHANTOM_GLIDER_WEAR)
            && EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment) > 0;
    }

    public static boolean canBind(ItemStack target) {
        return target.is(Items.BOOK) || aetherial.rune.AeRunes.isBlank(target)
            || target.is(ItemTags.CHEST_ARMOR_ENCHANTABLE);
    }

    public static int wear(ItemStack stack) {
        return Math.min(MAX_DAMAGE - 1, stack.getOrDefault(AeDataComponents.PHANTOM_GLIDER_WEAR, 0));
    }

    public static boolean canGlide(ItemStack stack) {
        return stack.is(ItemTags.CHEST_ARMOR_ENCHANTABLE) && stack.has(AeDataComponents.PHANTOM_GLIDER_WEAR)
            && EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream()
                .anyMatch(enchantment -> enchantment.is(AeEnchantments.PHANTOM_MANTLE))
            && wear(stack) < MAX_DAMAGE - 1;
    }

    public static boolean needsRepair(ItemStack stack) {
        return stack.has(AeDataComponents.PHANTOM_GLIDER_WEAR) && wear(stack) > 0;
    }

    public static void bind(ItemStack target, int elytraWear) {
        setWear(target, elytraWear);
    }

    public static void setWear(ItemStack stack, int damage) {
        int bounded = Math.clamp(damage, 0, MAX_DAMAGE - 1);
        stack.set(AeDataComponents.PHANTOM_GLIDER_WEAR, bounded);
        // The component is also what NeoForge uses to grant the flight attribute. Removing it when exhausted
        // prevents a spent glider from keeping flight while the chestplate remains wearable armour.
        if (stack.is(Items.ENCHANTED_BOOK) || aetherial.rune.AeRunes.isRune(stack)) return;
        if (bounded < MAX_DAMAGE - 1) {
            stack.set(DataComponents.GLIDER, new ItemStack(Items.ELYTRA).get(DataComponents.GLIDER));
        } else {
            stack.remove(DataComponents.GLIDER);
        }
    }

    public static void damage(ServerLevel level, ItemStack stack) {
        if (!canGlide(stack)) return;
        // The chestplate's enchantments, including Unbreaking, decide whether this use wears the wings.
        int amount = EnchantmentHelper.processDurabilityChange(level, stack, 1);
        if (amount > 0) setWear(stack, wear(stack) + amount);
    }

    public static int repair(ItemStack stack, int amount) {
        if (AeFragility.has(stack)) return 0;
        int fixed = Math.min(Math.max(0, amount), wear(stack));
        if (fixed > 0) setWear(stack, wear(stack) - fixed);
        return fixed;
    }
}
