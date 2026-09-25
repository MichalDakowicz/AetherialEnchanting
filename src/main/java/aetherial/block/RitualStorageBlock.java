package aetherial.block;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import aetherial.registry.AeBlockEntities;

/** A room reagent cache: use a held reagent to deposit, or click a lid quadrant empty-handed to withdraw. */
public class RitualStorageBlock extends Block implements EntityBlock {
    public RitualStorageBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RitualStorageBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                             BlockEntityType<T> type) {
        return type == AeBlockEntities.RITUAL_STORAGE.get()
            ? (world, pos, blockState, entity) -> RitualStorageBlockEntity.tick(world, pos, blockState,
                (RitualStorageBlockEntity) entity)
            : null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (RitualStorageBlockEntity.slotOf(stack) < 0) return InteractionResult.PASS;
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof RitualStorageBlockEntity storage) {
            int accepted = storage.insert(stack);
            if (accepted > 0 && !player.getAbilities().instabuild) stack.shrink(accepted);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof RitualStorageBlockEntity storage) {
            double x = hit.getLocation().x - pos.getX();
            double z = hit.getLocation().z - pos.getZ();
            int slot = (z < 0.5 ? 0 : 2) + (x < 0.5 ? 0 : 1);
            ItemStack taken;
            while (!(taken = storage.withdraw(slot)).isEmpty()) {
                if (!player.getInventory().add(taken)) player.drop(taken, false);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
        BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (entity instanceof RitualStorageBlockEntity storage) drops.addAll(storage.drops());
        return drops;
    }
}
