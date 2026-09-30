package aetherial.enchant;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

/**
 * Harvester: a hoe that right-clicks a whole plot of ripe crops at once.
 *
 * <p>Cellar {@code e2f80c91}. The user's answers: right-click with the hoe rather than breaking (breaking stays
 * vanilla), levels I–III reach a 3x3, 5x5 and 9x9 (see {@link HarvestArea}), the hoe takes <b>no durability</b>
 * for it, and it works with Replanter. There is no backlash — the enchantment ships no
 * {@code enchantment_backlash} entry and no ceiling — and nothing in this class rolls one.
 *
 * <h2>Only ripe crops, on the layer of the crop that was clicked</h2>
 *
 * <p>Every mature {@link FarmCrops crop} in the square is broken as the player would break it, and everything
 * else is left standing: an unripe crop taken early is a seed's worth of yield thrown away, and a click on a
 * field should never delete the fence beside it. The layer is the clicked crop's own, or the soil under one:
 * clicking the farmland beside a row works as well as clicking the wheat, which is what a player standing in
 * a furrow actually points at.
 *
 * <h2>How a crop is broken, and what was left out of vanilla's order</h2>
 *
 * <p>The sequence is {@code ServerPlayerGameMode.destroyBlock}'s: {@code playerWillDestroy} for the particles,
 * the removal, {@code destroy}, then {@code playerDestroy} to drop with the <i>real</i> tool. Fortune therefore
 * works, {@code BlockDropsEvent} fires per crop, and <b>Replanter composes for free</b>: it plants from that
 * event, after the block is gone, paying each crop's own seed. Neither enchantment knows the other exists.
 * {@code mineBlock} is the step left out, because it is what wears the tool and the user's rule is that this
 * does not. A creative player gets the removal without the drops, as they do by hand.
 *
 * <p><b>Deliberately not fired: the break event.</b> {@code BreakBlockEvent} is what claim mods cancel, and it is
 * also what the backlash machinery rolls on, so firing it for each of up to eighty-one crops would roll an
 * over-cap hoe's backlash eighty-one times for one click. The cost is that a protection mod which only listens
 * there does not see the extra crops; spawn protection, the world border and adventure-mode rules are still
 * respected, checked per column. Vein mining has the same gap for the same reason.
 *
 * <h2>Before the block, not after it</h2>
 *
 * <p>The event's first phase, {@code ITEM_BEFORE_BLOCK}, rather than the last that Furrow uses. A ripe sweet berry
 * bush answers a right-click in the block phase by picking its berries and returning success, which ends the
 * interaction before the last phase is ever consulted, so a handler there never sees a click on one. A gametest
 * that drives the block's own use proves it: moved to the last phase, the bush is picked and left standing.
 * Sneaking does nothing, as it does for Furrow.
 *
 * <p>A bush is taken whole, like any other ripe crop; with Replanter on the hoe it is replanted from its berries,
 * and without it the bush is gone. That is the one case where a plot is not left as it was found.
 */
public final class AeHarvester {
    private AeHarvester() {}

    /** Adds the listener to the game bus. Called once, from the mod constructor. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeHarvester::onUseItemOnBlock);
    }

    private static void onUseItemOnBlock(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_BEFORE_BLOCK
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack tool = event.getItemStack();
        if (player == null || player.isShiftKeyDown() || !tool.is(ItemTags.HOES)) {
            return;
        }

        int enchantmentLevel = AeEnchantmentLevels.of(level, tool, AeEnchantments.HARVESTER);
        if (enchantmentLevel <= 0) {
            return;
        }

        BlockPos centre = cropLayerCentre(level, event.getPos());
        if (centre == null) {
            return;
        }

        int harvested = 0;
        for (HarvestArea.Offset offset : HarvestArea.offsets(enchantmentLevel)) {
            BlockPos pos = centre.offset(offset.dx(), 0, offset.dz());
            if (!level.isLoaded(pos) || !player.mayInteract(level, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!FarmCrops.isMature(state) || restricted(level, player, pos)) {
                continue;
            }
            harvest(level, player, pos, state, tool);
            harvested++;
        }

        // Nothing ripe means nothing happened, and a click that did nothing should behave as it always did.
        // SUCCESS_SERVER rather than SUCCESS because the client, which predicts nothing here, cannot start the
        // swing itself.
        if (harvested > 0) {
            event.cancelWithResult(InteractionResult.SUCCESS_SERVER);
        }
    }

    /**
     * The position the square is centred on: the clicked crop, or the crop above the clicked soil.
     *
     * @return null when the click was on neither, so the hoe behaves as it always has
     */
    private static BlockPos cropLayerCentre(ServerLevel level, BlockPos clicked) {
        if (FarmCrops.isCrop(level.getBlockState(clicked))) {
            return clicked;
        }
        BlockPos above = clicked.above();
        return FarmCrops.isCrop(level.getBlockState(above)) ? above : null;
    }

    /** Adventure and spectator rules, as {@code ServerPlayerGameMode.destroyBlock} applies them per block. */
    private static boolean restricted(ServerLevel level, Player player, BlockPos pos) {
        GameType mode = player.gameMode();
        return mode == null || player.blockActionRestricted(level, pos, mode);
    }

    private static void harvest(ServerLevel level, Player player, BlockPos pos, BlockState state, ItemStack tool) {
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        BlockState adjusted = state.getBlock().playerWillDestroy(level, pos, state, player);

        // Creative removes without dropping, exactly as breaking by hand does, and so gets no replant either.
        boolean canHarvest = !player.preventsBlockDrops() && adjusted.canHarvestBlock(level, pos, player);
        boolean removed = adjusted.onDestroyedByPlayer(
            level, pos, player, tool, canHarvest, level.getFluidState(pos));
        if (removed) {
            adjusted.getBlock().destroy(level, pos, adjusted);
            if (canHarvest) {
                adjusted.getBlock().playerDestroy(level, player, pos, adjusted, blockEntity, tool);
            }
        }
    }
}
