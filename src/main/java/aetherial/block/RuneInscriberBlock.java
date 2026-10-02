package aetherial.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import aetherial.menu.RuneMenu;

/** A separate, standalone workstation: the altar prepares the power, this block transfers it. */
public final class RuneInscriberBlock extends ShapedComponentBlock {
    public RuneInscriberBlock(Properties properties) { super(properties, AeBlockShapes.RUNE_INSCRIBER); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                                BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                new RuneMenu(id, inventory, pos), Component.translatable("block.aetherial.rune_inscriber")),
                buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.SUCCESS;
    }
}
