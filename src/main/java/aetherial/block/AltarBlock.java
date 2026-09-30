package aetherial.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import aetherial.registry.AeBlockEntities;


/**
 * The Aetherial Altar — the one block a player opens, and the origin every structure measurement is taken from.
 *
 * <p>It opens the structure, extraction and Inscription pages. Its block entity keeps the worked item between
 * visits, while the room's shelves keep extracted enchantments.
 *
 * <p><b>A ticker that runs rituals and nothing else</b> — the block entity's javadoc says why it used to be a rule
 * that there was none, and what of that rule survived.
 *
 * <p>Kept as a subclass of plain {@link Block} rather than of anything more specific: the altar's properties —
 * its strength, sound and tool requirement — are declared in {@code AeBlocks} beside the five component blocks,
 * so that the roster reads as one table rather than as one block with opinions and five without.
 */
public class AltarBlock extends ShapedComponentBlock implements EntityBlock {
    public AltarBlock(Properties properties) {
        super(properties, AeBlockShapes.ALTAR);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AltarBlockEntity(pos, state);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
        BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (entity instanceof AltarBlockEntity altar && !altar.item().isEmpty()) {
            drops.add(altar.item().copy());
        }
        if (entity instanceof AltarBlockEntity altar && !altar.lapisContainer().getItem(0).isEmpty()) {
            drops.add(altar.lapisContainer().getItem(0).copy());
        }
        return drops;
    }

    /**
     * Opens the panel.
     *
     * <p>{@code SUCCESS} on the client without opening anything, which is the standard shape and not a
     * shortcut: the menu is opened by the server, and the client returning {@code CONSUME} instead would cost
     * the swing animation that tells the player the click registered at all.
     *
     * <p>The room is surveyed once, by the block entity, while the menu is built — see its
     * {@code writeClientSideData}. {@code AltarMenu} carries why that snapshot is not refreshed while the
     * screen is open.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)
                || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
            return InteractionResult.PASS;
        }

        // The item is being worked, and a screen with a slot would be a hand in the ritual. Refused with a line
        // rather than silently, because a block that ignores a click reads as a broken block.
        if (altar.ritualRunning()) {
            serverPlayer.sendSystemMessage(Component.translatable("message.aetherial.ritual.under_way"), true);
            return InteractionResult.SUCCESS;
        }

        // No extra-data writer: the block entity fills the buffer from the menu it was handed, through
        // writeClientSideData. Writing it here would mean a second scan of the room and two answers whose
        // agreement depended on which callback NeoForge happens to run first -- see AltarBlockEntity.
        serverPlayer.openMenu(altar);
        return InteractionResult.SUCCESS;
    }

    /**
     * Both sides, and it returns on its first line when no ritual is running — see {@code AltarBlockEntity} for
     * why a ticker exists at all on a block whose javadoc used to forbid one.
     */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                             BlockEntityType<T> type) {
        return type == AeBlockEntities.ALTAR.get()
            ? (world, pos, blockState, entity) -> AltarBlockEntity.tick(world, pos, blockState,
                (AltarBlockEntity) entity)
            : null;
    }
}
