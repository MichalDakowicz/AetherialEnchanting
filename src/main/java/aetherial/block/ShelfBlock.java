package aetherial.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The Aetherial Shelf — <b>the block the library is actually kept in</b>.
 *
 * <p>Settled 2026-09-21, and it corrects where the library first went. The books are not part of the altar:
 * they live in the shelves, which is why breaking an altar does nothing to them. The altar is the surface you
 * search and file from, not the container — and that is what makes section 14's capacity rule literally true
 * rather than merely numerically true. A room holds what its shelves hold, so "count shelves and know your
 * capacity" is not a formula the altar applies, it is a description of where the books are.
 *
 * <p><b>The only component block with a block entity</b>, and the only one that needs one. The other four are
 * plain {@code Block}s because a component's whole job is to exist and be found; a shelf's job is to hold
 * something, which is a different kind of thing. {@code AeBlocks}' javadoc says the five are plain and stay
 * that way — that is now four.
 *
 * <p><b>This backend keeps the shelf unopened.</b> The altar is still the searchable and filing surface, so
 * six independent screens would bring back the wall of chests the library exists to avoid. If a later shelf
 * screen accepts multi-enchantment books directly, it must reach a connected altar to pay for the extra blank
 * books before it writes any slots.
 */
public class ShelfBlock extends Block implements EntityBlock {
    public ShelfBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShelfBlockEntity(pos, state);
    }

}
