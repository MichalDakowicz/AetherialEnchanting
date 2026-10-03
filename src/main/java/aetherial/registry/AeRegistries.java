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
        AeParticles.PARTICLES.register(modBus);
        // Before the items, because each block registers its own BlockItem into AeItems.ITEMS as a side effect
        // of being declared. Touching AeBlocks first is what fills the item register with them.
        AeBlocks.BLOCKS.register(modBus);
        AeItems.ITEMS.register(modBus);
        aetherial.artifact.AeArtifacts.ITEMS.register(modBus);
        aetherial.artifact.AeArtifactEncounters.ENTITIES.register(modBus);
        aetherial.artifact.AeArtifactChestLoot.SERIALIZERS.register(modBus);
        // After the blocks, and not only for tidiness: a BlockEntityType is built from the block instances it
        // is valid for, so AeBlocks' holders have to be resolvable by the time the type's supplier runs.
        AeBlockEntities.BLOCK_ENTITIES.register(modBus);
        // Block capabilities refer to registered block entity types, so attach this listener immediately after
        // their deferred register and keep all mod-bus registrations gathered here.
        AeCapabilities.register(modBus);
        AeMenus.MENUS.register(modBus);
        AeDataComponents.DATA_COMPONENTS.register(modBus);
        // Independent of everything above: an attachment is state on a player, so it shares no ordering
        // constraint with the blocks, items or menus. Listed beside the data components because the two are
        // the mod's two kinds of carried state and reading them together is what stops one being forgotten.
        AeAttachments.register(modBus);
        // Entities are independent of the rest: an essence mote is spawned by code, never by a block or an
        // item, so nothing above has to exist first.
        AeEntities.register(modBus);
        // Not a DeferredRegister: a datapack registry is declared by listening for an event rather than by
        // attaching a register, and its contents arrive from datapacks at world load. Listed here anyway so
        // that this method stays the one honest answer to "what does this mod register".
        AeDataRegistries.register(modBus);
        // Registered last: its display items are a live view of AeItems.ITEMS, so every item holder has to
        // exist before the tab is built.
        AeCreativeTab.CREATIVE_MODE_TABS.register(modBus);
    }
}
