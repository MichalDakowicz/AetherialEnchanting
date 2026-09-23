package aetherial.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import aetherial.AetherialEnchanting;
import aetherial.block.AltarBlockEntity;
import aetherial.block.BookStorageBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.block.ShelfBlockEntity;

/**
 * Block entity types: the altar's room view, shelves' books and pedestals' offerings.
 *
 * <p><b>26.2 has no {@code BlockEntityType.Builder}</b> — the type is constructed directly from a factory and
 * the blocks it is valid for, which is what the registration below does. Code ported from a 1.21-era guide
 * calls {@code BlockEntityType.Builder.of(...).build(null)} and does not compile. The workspace's other mod
 * carries the same note.
 *
 * <p><b>Nothing here is a ticker, and that is a standing rule rather than a current fact.</b> The altar's job
 * is to answer questions when asked — what is in the room, what may be done here — and every one of those
 * answers is expensive enough that computing it twenty times a second for nobody would be the mod's single
 * worst performance decision. See {@code AltarBlockEntity}.
 */
public final class AeBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AetherialEnchanting.MOD_ID);

    /** The altar's cached view of its room. Section 2 — the cache the scan has been waiting for. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AltarBlockEntity>> ALTAR =
            BLOCK_ENTITIES.register("aetherial_altar",
                    () -> new BlockEntityType<>(AltarBlockEntity::new, AeBlocks.ALTAR.get()));

    /**
     * What one shelf holds. Section 4 — <b>the library lives in the shelves, not in the altar</b>, which is why
     * breaking an altar does nothing to a player's books.
     */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShelfBlockEntity>> SHELF =
            BLOCK_ENTITIES.register("shelf",
                    () -> new BlockEntityType<>(ShelfBlockEntity::new, AeBlocks.SHELF.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PedestalBlockEntity>> PEDESTAL =
            BLOCK_ENTITIES.register("pedestal",
                    () -> new BlockEntityType<>(PedestalBlockEntity::new, AeBlocks.PEDESTAL.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BookStorageBlockEntity>> BOOK_STORAGE =
            BLOCK_ENTITIES.register("book_storage",
                    () -> new BlockEntityType<>(BookStorageBlockEntity::new, AeBlocks.BOOK_STORAGE.get()));

    private AeBlockEntities() {}
}
