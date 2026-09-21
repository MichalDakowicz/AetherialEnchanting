package aetherial.block;

import net.minecraft.core.BlockPos;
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

import aetherial.menu.AltarMenu;

/**
 * The Aetherial Altar — the one block a player opens, and the origin every structure measurement is taken from.
 *
 * <p><b>It opens section 2's structure panel, and nothing else yet.</b> Section 3's ritual surface — an item, a
 * tome, a chosen enchantment and a commit — is unbuilt and cannot be built until the tome item and the cost
 * exist. What the panel does carry is the half of section 2 that is already true: what the room contains and
 * what obstruction has cost it, which is the feedback that section calls mandatory rather than a nicety.
 *
 * <p><b>No ticker</b>, and the block entity's javadoc says why that is a rule rather than an omission.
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

    /**
     * Opens the panel.
     *
     * <p>{@code SUCCESS} on the client without opening anything, which is the standard shape and not a
     * shortcut: the menu is opened by the server, and the client returning {@code CONSUME} instead would cost
     * the swing animation that tells the player the click registered at all.
     *
     * <p>The survey is taken here, on the server, and written into the menu's extra-data buffer — so the panel
     * the player sees is the room as it was at this instant. {@code AltarMenu} carries why that snapshot is not
     * refreshed while the screen is open.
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

        serverPlayer.openMenu(altar, buffer -> {
            buffer.writeBlockPos(pos);
            AltarMenu.writeSurvey(buffer, altar.surveyForOpening(serverLevel));
        });
        return InteractionResult.SUCCESS;
    }
}
