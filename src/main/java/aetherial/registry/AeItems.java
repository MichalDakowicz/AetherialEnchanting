package aetherial.registry;

import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.world.item.Item;
import aetherial.AetherialEnchanting;
import aetherial.item.EssenceBottleItem;
import aetherial.item.GuidebookItem;

/**
 * Item registry.
 *
 * <p>Everything registered here shows up in the mod's creative tab automatically, because
 * {@link AeCreativeTab} is fed from {@link #ITEMS}'s entry list rather than from a hand-maintained second list.
 */
public final class AeItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AetherialEnchanting.MOD_ID);

    /** The focus consumed by each level pushed beyond vanilla's cap. */
    public static final DeferredItem<Item> AETHERIAL_TOME = ITEMS.registerSimpleItem("aetherial_tome");

    /** A throwable source of the player's second experience pool. */
    public static final DeferredItem<EssenceBottleItem> ESSENCE_BOTTLE =
        ITEMS.registerItem("essence_bottle", EssenceBottleItem::new);

    /** A portable reference for the altar, components, recipes and enchantments. */
    public static final DeferredItem<GuidebookItem> GUIDEBOOK =
        ITEMS.registerItem("guidebook", GuidebookItem::new, properties -> properties.stacksTo(1));

    public static final DeferredItem<aetherial.rune.RuneItem> RUNE =
        ITEMS.registerItem("rune", aetherial.rune.RuneItem::new);

    private AeItems() {}
}
