package aetherial.registry;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;

import aetherial.block.RitualStorageResourceHandler;

/** Capability providers for the mod's block entities. */
public final class AeCapabilities {
    private AeCapabilities() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(AeCapabilities::onRegisterCapabilities);
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
            Capabilities.Item.BLOCK,
            AeBlockEntities.BOOK_STORAGE.get(),
            (storage, side) -> VanillaContainerWrapper.of(storage));
        event.registerBlockEntity(
            Capabilities.Item.BLOCK,
            AeBlockEntities.SHELF.get(),
            (shelf, side) -> VanillaContainerWrapper.of(shelf));
        event.registerBlockEntity(
            Capabilities.Item.BLOCK,
            AeBlockEntities.RITUAL_STORAGE.get(),
            (storage, side) -> new RitualStorageResourceHandler(storage));
    }
}
