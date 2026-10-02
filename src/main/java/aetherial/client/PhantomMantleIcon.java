package aetherial.client;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.registry.AeDataComponents;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Adds vanilla elytra art behind a bonded chestplate's live inventory model. */
public final class PhantomMantleIcon {
    private PhantomMantleIcon() {}

    public static boolean hasBondedWings(ItemStack stack) {
        return stack.is(ItemTags.CHEST_ARMOR_ENCHANTABLE) && !stack.is(Items.ELYTRA)
            && stack.has(AeDataComponents.PHANTOM_GLIDER_WEAR)
            && stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).keySet().stream()
                .anyMatch(enchantment -> enchantment.is(AeEnchantments.PHANTOM_MANTLE));
    }

    public static void appendUnderlay(ItemModelResolver resolver, ItemStackRenderState output, ItemStack chestplate,
                                      ItemDisplayContext context, @Nullable Level level, @Nullable ItemOwner owner,
                                      int seed) {
        if (context != ItemDisplayContext.GUI || !hasBondedWings(chestplate)) return;

        // A fresh elytra uses Minecraft's normal generated item model, including resource-pack replacements.
        // Its wear selects vanilla's broken model when the bound glider is exhausted. Appending before the
        // chestplate leaves the latter's dynamic model, tint and glint in front without replacing any asset.
        ItemStack wings = new ItemStack(Items.ELYTRA);
        wings.setDamageValue(AePhantomMantle.wear(chestplate));
        resolver.appendItemLayers(output, wings, context, level, owner, seed);
    }
}
