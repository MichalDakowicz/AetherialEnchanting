package aetherial.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import aetherial.AetherialEnchanting;

/**
 * The mod's single creative tab.
 *
 * <p>Its contents come straight from {@link AeItems#ITEMS}, so an item cannot be registered and then forgotten
 * here.
 *
 * <p>The icon is a vanilla enchanted book rather than one of ours, because the base layer has no items yet and
 * a tab whose icon is a placeholder item outlives the placeholder — the item gets deleted, the icon call keeps
 * compiling against whatever replaced it, and the tab quietly shows the wrong thing. Swap this for the mod's
 * own signature item when there is one.
 */
public final class AeCreativeTab {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AetherialEnchanting.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN =
            CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + AetherialEnchanting.MOD_ID))
                    .icon(() -> new ItemStack(Items.ENCHANTED_BOOK))
                    .displayItems(AeItems.ITEMS.getEntries())
                    .build());

    private AeCreativeTab() {}
}
