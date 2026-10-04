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
import aetherial.block.RitualStorageBlockEntity;

/**
 * Block entity types: the altar's room view, shelves' books, pedestals' offerings and reagent storage.
 *
 * <p><b>26.2 has no {@code BlockEntityType.Builder}</b> — the type is constructed directly from a factory and
 * the blocks it is valid for, which is what the registration below does. Code ported from a 1.21-era guide
 * calls {@code BlockEntityType.Builder.of(...).build(null)} and does not compile. The workspace's other mod
 * carries the same note.
 *
 * <p>Storage ticks only while offerings are flying. The altar's room survey remains on demand: scanning
 * the room twenty times a second would be far costlier than advancing a handful of visible flights.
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

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<aetherial.block.RuneInscriberBlockEntity>> RUNE_INSCRIBER =
            BLOCK_ENTITIES.register("rune_inscriber", () -> new BlockEntityType<>(
                aetherial.block.RuneInscriberBlockEntity::new, AeBlocks.RUNE_INSCRIBER.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BookStorageBlockEntity>> BOOK_STORAGE =
            BLOCK_ENTITIES.register("book_storage",
                    () -> new BlockEntityType<>(BookStorageBlockEntity::new, AeBlocks.BOOK_STORAGE.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RitualStorageBlockEntity>> RITUAL_STORAGE =
            BLOCK_ENTITIES.register("ritual_storage",
                    () -> new BlockEntityType<>(RitualStorageBlockEntity::new, AeBlocks.RITUAL_STORAGE.get()));

    private AeBlockEntities() {}
}
