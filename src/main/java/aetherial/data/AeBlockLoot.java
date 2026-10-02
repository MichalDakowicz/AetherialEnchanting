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
 * <p>Every block drops itself. The altar, pedestals and ritual storage add their held stacks in their own
 * {@code getDrops} overrides, so breaking one cannot silently erase a player's item or reagents.
 */
public class AeBlockLoot extends BlockLootSubProvider {
    private static final List<Block> BLOCKS = Stream
            .concat(Stream.of(AeBlocks.ALTAR.get(), AeBlocks.BOOK_STORAGE.get(),
                    AeBlocks.RITUAL_STORAGE.get(), AeBlocks.RUNE_INSCRIBER.get()),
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
