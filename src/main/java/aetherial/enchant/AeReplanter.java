package aetherial.enchant;

import java.util.Iterator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * Replanter: a hoe that puts a grown crop back where it broke it.
 *
 * <p>Cellar {@code 39e23b12}. Only the hoe's half is built. The axe's half, replanting a felled tree, was tied by
 * the user to Timber (Cellar {@code 26f83fce}, not built), and it will find the sapling by what the tree's leaves
 * drop, with mangrove the exception because its propagule grows on the leaves instead of falling from them.
 * Nothing here is shaped around that yet, on purpose: a tree has no {@code age}, and forcing one class to
 * hold both would have meant guessing the second half.
 *
 * <h2>The seed is paid for, and the drops are asked first</h2>
 *
 * <p>The user's answer: one seed is taken from what the crop dropped, and only if that had none, one from the
 * player's inventory. If neither has one, nothing is planted. Planting from nothing was the alternative that
 * lost, because it makes a seed-bearing crop pay out its whole yield for free every harvest. Wheat's seeds are
 * a random drop that is occasionally none at all, which is what makes the inventory fallback earn its place
 * rather than being a formality.
 *
 * <p>The seed is {@code Block.asItem()}, which is the item that places the crop: wheat seeds for wheat, the
 * carrot for carrots, the nether wart for nether wart, cocoa beans, sweet berries. No table of seeds is kept,
 * so another mod's crop only has to be a block item.
 *
 * <h2>Why the drops event, and why it may do nothing</h2>
 *
 * <p>{@link BlockDropsEvent} is the one place that holds the drops before they exist in the world, which is
 * the only moment a seed can be taken out of them. The price is that its own documentation makes no promise about
 * the block: it is gone already or removed once the event ends. A player breaking a block with a tool goes
 * through {@code playerDestroy}, which removes it first, so that is the case this handles. If the position is
 * not air the block is still standing, planting would be overwritten, and nothing is taken.
 *
 * <p><b>Harvester composes with it for free.</b> It breaks crops through the same drops path, so a hoe that
 * carries both replants everything it harvests, each crop paying its own seed, without either class knowing the
 * other exists.
 *
 * <p>Immature crops are left alone and sneaking skips it, both the user's answers: without the first, a field
 * could never be cleared with the hoe that farms it, since an unripe crop would drop its seed and take it straight
 * back; the second is the same escape hatch vein mining and Furrow have.
 */
public final class AeReplanter {
    private AeReplanter() {}

    /** Adds the listener to the game bus. Called once, from the mod constructor. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeReplanter::onBlockDrops);
    }

    private static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player player) || player.isShiftKeyDown()) {
            return;
        }

        ServerLevel level = event.getLevel();
        ItemStack tool = event.getTool();
        BlockState broken = event.getState();
        BlockPos pos = event.getPos();
        if (!tool.is(ItemTags.HOES) || !FarmCrops.isMature(broken)
                || AeEnchantmentLevels.of(level, tool, AeEnchantments.REPLANTER) <= 0) {
            return;
        }

        // Still standing, so anything planted now would be overwritten by the removal that follows.
        if (!level.getBlockState(pos).isAir()) {
            return;
        }

        // A crop that cannot stand where it grew -- cocoa whose log was the thing that was cut -- would pop
        // straight off again, and the seed it cost would be a seed thrown away.
        BlockState seedling = FarmCrops.seedling(broken);
        if (!seedling.canSurvive(level, pos) || !takeSeed(event.getDrops(), player, broken.getBlock().asItem())) {
            return;
        }

        level.setBlock(pos, seedling, Block.UPDATE_ALL);
    }

    /**
     * Removes one seed, from the drops if they hold one and from the inventory if not.
     *
     * <p>The drops list is edited in place, so the seed the crop gave is the seed it plants and the player
     * collects the rest. A stack of one is removed from the list outright rather than left at zero.
     * The inventory search covers the main slots and the offhand and skips armour, where a stack of seeds is
     * never carried on purpose.
     *
     * @return whether a seed was found and taken
     */
    static boolean takeSeed(List<ItemEntity> drops, Player player, Item seed) {
        Iterator<ItemEntity> each = drops.iterator();
        while (each.hasNext()) {
            ItemEntity drop = each.next();
            ItemStack stack = drop.getItem();
            if (stack.is(seed)) {
                if (stack.getCount() <= 1) {
                    each.remove();
                } else {
                    drop.setItem(stack.copyWithCount(stack.getCount() - 1));
                }
                return true;
            }
        }

        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack carried = inventory.getItem(slot);
            if (carried.is(seed)) {
                carried.shrink(1);
                return true;
            }
        }
        ItemStack offhand = inventory.getItem(Inventory.SLOT_OFFHAND);
        if (offhand.is(seed)) {
            offhand.shrink(1);
            return true;
        }
        return false;
    }
}
