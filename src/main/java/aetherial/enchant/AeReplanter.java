package aetherial.enchant;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Replanter: a hoe that puts a grown crop back where it broke it.
 *
 * <p>Cellar {@code 39e23b12}. On a hoe it plants a broken crop back, which is this class. On an axe it plants a
 * sapling where a tree stood, and that half is {@link #plantSapling}, called by Timber after it fells a tree:
 * the user tied it to Timber (Cellar {@code 26f83fce}), so an axe that breaks one log at a time replants
 * nothing. A tree has no {@code age} to test for maturity and no drops to take a seed from, so the two halves
 * share the seed rule and the shield and little else.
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
 * <h2>The seedling is shielded from the player who planted it, briefly</h2>
 *
 * <p>A crop has no hardness, so a player holding the attack button breaks the seedling this class just planted:
 * vanilla waits five ticks between breaks and then breaks whatever is under the crosshair, and the seed is spent
 * for nothing. For {@link #GRACE_TICKS} after planting, <i>that player's</i> attempts to break that block are
 * cancelled; anyone else, and any other block, is unaffected. The alternatives that lost were shielding the seedling
 * until it grows, which would make the hoe that farms a field unable to clear it, and shielding it from every
 * player, which protects against nobody who was ever the problem.
 *
 * <p>The window is a tick count rather than "until the button is released" because the server cannot see a release:
 * a held button and a fresh click both arrive as the same start-of-break packet. The cost is that a player who keeps
 * holding still through the whole window breaks the seedling once it ends, which is the same as any other seedling.
 *
 * <p>Immature crops are left alone and sneaking skips it, both the user's answers: without the first, a field
 * could never be cleared with the hoe that farms it, since an unripe crop would drop its seed and take it straight
 * back; the second is the same escape hatch vein mining and Furrow have.
 */
public final class AeReplanter {
    /**
     * How long the player who planted a seedling cannot break it: one second.
     *
     * <p><b>Provisional.</b> Vanilla retries a held break every six ticks or so, so this covers three retries and
     * leaves time to let go of the button. It is the only number in this class and lives here so a tuning pass is
     * one line.
     */
    public static final int GRACE_TICKS = 20;

    /** Which block, in which dimension. A position alone would shield the same coordinates in the Nether. */
    private record Spot(ResourceKey<Level> dimension, long pos) {}

    /** Who may not break it, what stands there, and the game time the shield ends. */
    private record Shield(UUID player, long until, Block block) {}

    /**
     * The seedlings currently shielded. Static because the listeners are, and small because entries end after a
     * second and are pruned each time one is added. Cleared when the server stops so a world reloaded in the same
     * game session cannot inherit a shield timed against the old world's clock.
     */
    private static final Map<Spot, Shield> SHIELDS = new HashMap<>();

    private AeReplanter() {}

    /** Adds the listener to the game bus. Called once, from the mod constructor. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeReplanter::onBlockDrops);
        gameBus.addListener(AeReplanter::onBreakBlock);
        gameBus.addListener(ServerStoppedEvent.class, event -> SHIELDS.clear());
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
        shield(level, pos, player, seedling.getBlock());
    }

    /**
     * Plants a sapling where a tree stood, paying for it from the player's inventory.
     *
     * <p>Called by Timber a moment after it fells a tree, for an axe that also carries Replanter (Cellar
     * {@code 39e23b12}, the tree half). The seed comes from the inventory alone: a log drops no sapling, so the
     * drops-first rule that serves crops has nothing to look at here, and the leaves that do drop saplings decay
     * later, into the world, where nothing is collecting them. The rule is otherwise the crops': no sapling
     * carried, nothing planted; sneaking is checked by the caller; the planted sapling is shielded from the
     * player who planted it, because a held attack button breaks a sapling as readily as a seedling.
     *
     * @return whether a sapling was planted
     */
    public static boolean plantSapling(ServerLevel level, Player player, BlockPos pos, Item sapling) {
        if (!(sapling instanceof BlockItem blockItem)) {
            return false;
        }
        BlockState state = blockItem.getBlock().defaultBlockState();
        // The base log has been broken by now; anything else standing there is not ours to replace. And a
        // sapling that could not stand where the tree did -- a trunk on a platform -- would pop straight off.
        if (!level.isLoaded(pos) || !player.mayInteract(level, pos) || player.gameMode() == null
                || player.blockActionRestricted(level, pos, player.gameMode())
                || !level.getBlockState(pos).isAir() || !state.canSurvive(level, pos)
                || !takeSeed(List.of(), player, sapling)) {
            return false;
        }
        level.setBlock(pos, state, Block.UPDATE_ALL);
        shield(level, pos, player, state.getBlock());
        return true;
    }

    private static void shield(ServerLevel level, BlockPos pos, Player player, Block planted) {
        long now = level.getGameTime();
        SHIELDS.values().removeIf(shield -> shield.until() <= now);
        SHIELDS.put(new Spot(level.dimension(), pos.asLong()),
            new Shield(player.getUUID(), now + GRACE_TICKS, planted));
    }

    /**
     * Refuses the planting player's break of their own seedling while the shield lasts.
     *
     * <p>The client is told, because this cancels on the server only: the client predicted the break and would
     * otherwise show a missing crop that is still there. It also means a held button flickers the seedling for a
     * moment rather than being silently ignored, which is the honest picture of what is happening.
     */
    private static void onBreakBlock(BreakBlockEvent event) {
        if (SHIELDS.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        Spot spot = new Spot(level.dimension(), event.getPos().asLong());
        Shield shield = SHIELDS.get(spot);
        if (shield == null) {
            return;
        }
        if (level.getGameTime() >= shield.until()) {
            SHIELDS.remove(spot);
            return;
        }

        // The block must still be what was planted, and still young: if something else stands there now the
        // shield is stale and the break is nothing to do with it, and a crop that has somehow grown is a crop
        // like any other.
        BlockState state = event.getState();
        if (shield.player().equals(event.getPlayer().getUUID()) && state.is(shield.block())
                && !FarmCrops.isMature(state)) {
            event.setCanceled(true);
            event.setNotifyClient(true);
        }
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
