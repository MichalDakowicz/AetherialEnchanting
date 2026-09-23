package aetherial.data;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import aetherial.registry.AeBlocks;

/**
 * Block loot.
 *
 * <p>Every block drops itself, and none of them carries anything yet — no component holds items, and the altar
 * has no inventory until the essence pool and the worked-item slot are built. When it does, the drop is the
 * decision to revisit: an altar item that silently carried a full essence pool would make the pool pocketable.
 */
public class AeBlockLoot extends BlockLootSubProvider {
    private static final List<Block> BLOCKS = Stream
            .concat(Stream.of(AeBlocks.ALTAR.get(), AeBlocks.BOOK_STORAGE.get()),
                AeBlocks.BY_ROLE.values().stream().map(holder -> holder.get()))
            .toList();

    public AeBlockLoot(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.VANILLA_SET, registries);
    }

    @Override
    protected void generate() {
        BLOCKS.forEach(this::dropSelf);
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return BLOCKS;
    }
}
