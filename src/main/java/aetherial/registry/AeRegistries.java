package aetherial.registry;

import net.neoforged.bus.api.IEventBus;

/**
 * The one place the mod's deferred registers are attached to the mod bus.
 *
 * <p>Class-loading order matters here: each {@code Ae*} holder registers its contents in a static initialiser,
 * so touching the holder is what fills the register. Listing them all in one method keeps that implicit
 * dependency from being spread across the entry point.
 */
public final class AeRegistries {
    private AeRegistries() {}

    public static void register(IEventBus modBus) {
        AeItems.ITEMS.register(modBus);
        // Registered last: its display items are a live view of AeItems.ITEMS, so every item holder has to
        // exist before the tab is built.
        AeCreativeTab.CREATIVE_MODE_TABS.register(modBus);
    }
}
