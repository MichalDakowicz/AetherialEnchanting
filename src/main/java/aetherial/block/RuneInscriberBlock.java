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
import aetherial.registry.AeBlockEntities;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** A separate, standalone workstation: the altar prepares the power, this block transfers it. */
public final class RuneInscriberBlock extends ShapedComponentBlock implements EntityBlock {
    public RuneInscriberBlock(Properties properties) { super(properties, AeBlockShapes.RUNE_INSCRIBER); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                                BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (level.getBlockEntity(pos) instanceof RuneInscriberBlockEntity inscriber && inscriber.busy()) {
                serverPlayer.sendSystemMessage(Component.translatable("message.aetherial.ritual.under_way"), true);
                return InteractionResult.SUCCESS;
            }
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                new RuneMenu(id, inventory, pos), Component.translatable("block.aetherial.rune_inscriber")),
                buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RuneInscriberBlockEntity(pos, state);
    }

    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        return type == AeBlockEntities.RUNE_INSCRIBER.get()
            ? (world, pos, blockState, entity) -> RuneInscriberBlockEntity.tick(world, pos, blockState,
                (RuneInscriberBlockEntity) entity) : null;
    }

    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof RuneInscriberBlockEntity inscriber) {
            for (int slot = 0; slot < 2; slot++) {
                if (!inscriber.inputs().getItem(slot).isEmpty()) drops.add(inscriber.inputs().getItem(slot).copy());
            }
        }
        return drops;
    }
}
