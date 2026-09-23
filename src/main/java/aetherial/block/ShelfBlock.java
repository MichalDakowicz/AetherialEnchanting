package aetherial.block;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

import aetherial.library.AeLibrary;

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
 * <p><b>No {@code useWithoutItem}.</b> A shelf is not opened: section 4's library is searchable data reached
 * from one surface, and six shelves each with their own screen would be the wall of chests the section exists
 * to avoid. Right-clicking one does nothing on purpose.
 */
public class ShelfBlock extends Block implements EntityBlock {
    public ShelfBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShelfBlockEntity(pos, state);
    }

    /** Breaking a shelf returns every stored enchantment as a physical enchanted book. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
        BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (!(entity instanceof ShelfBlockEntity shelf) || shelf.getLevel() == null) {
            return drops;
        }

        shelf.library().tallies().forEach((entry, count) ->
            AeLibrary.resolve(shelf.getLevel().registryAccess(), entry).ifPresent(enchantment -> {
                for (int copy = 0; copy < count; copy++) {
                    drops.add(EnchantmentHelper.createBook(
                        new EnchantmentInstance(enchantment, entry.level())));
                }
            }));
        return drops;
    }
}
