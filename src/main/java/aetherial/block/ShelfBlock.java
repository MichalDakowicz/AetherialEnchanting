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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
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
 * <p>The shelf has its own physical inventory screen, but only while a reachable altar connects it to the
 * library. The altar remains the searchable view over every connected shelf; opening one shelf is a local
 * maintenance surface, not a second library. It also gives direct book filing somewhere precise to land, and
 * the menu rechecks the connection before charging that altar's nearby Book Storage.
 */
public class ShelfBlock extends Block implements EntityBlock {
    public ShelfBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShelfBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof ShelfBlockEntity shelf)) {
            return InteractionResult.PASS;
        }
        if (shelf.connectedAltar(serverLevel).isEmpty()) {
            serverPlayer.sendSystemMessage(Component.translatable("message.aetherial.shelf.no_connected_altar"),
                true);
            return InteractionResult.SUCCESS;
        }

        // createMenu resolves the connection again. A shelf that became disconnected between this check and
        // menu construction is refused there too, so the screen can never open against a stale altar link.
        serverPlayer.openMenu(shelf);
        return InteractionResult.SUCCESS;
    }

}
