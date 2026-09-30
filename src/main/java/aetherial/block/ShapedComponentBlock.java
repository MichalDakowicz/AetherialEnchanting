package aetherial.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A static component silhouette without a separate subclass for each decorative stone or bowl.
 *
 * <p>Keeping shape independent of the level lets vanilla cache it. The inherited collision implementation
 * already uses the selection shape, so two independently maintained shapes cannot drift apart.
 */
public class ShapedComponentBlock extends Block {
    private final VoxelShape shape;

    public ShapedComponentBlock(Properties properties, VoxelShape shape) {
        super(properties);
        this.shape = shape;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shape;
    }
}
