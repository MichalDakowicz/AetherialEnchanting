package aetherial.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The Aetherial Altar — the one block a player opens, and the origin every structure measurement is taken from.
 *
 * <p>It is a block with an entity and nothing else yet. <b>No {@code useWithoutItem}</b>, because there is no
 * menu to open: section 3's ritual GUI is unbuilt, and a block that opened an empty screen would be a worse
 * first impression than one that does nothing. <b>No ticker</b>, and the block entity's javadoc says why that
 * is a rule rather than an omission.
 *
 * <p>Kept as a subclass of plain {@link Block} rather than of anything more specific: the altar's properties —
 * its strength, sound and tool requirement — are declared in {@code AeBlocks} beside the five component blocks,
 * so that the roster reads as one table rather than as one block with opinions and five without.
 */
public class AltarBlock extends Block implements EntityBlock {
    public AltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AltarBlockEntity(pos, state);
    }
}
