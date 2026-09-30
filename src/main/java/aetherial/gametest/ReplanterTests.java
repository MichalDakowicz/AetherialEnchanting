package aetherial.gametest;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeReplanter;

/**
 * Does Replanter plant the crop back, from the right place, and only when it should?
 *
 * <p>The drops event is posted directly with a drops list the test builds, rather than breaking a crop and
 * reading what fell. Wheat's seeds are a random drop, so a test that broke a real crop would sometimes exercise
 * the drops path and sometimes the inventory one, and could not say which it had reached. Posting the event is
 * still the real seam: it is exactly what {@code Block.dropResources} does, and the listener under test cannot
 * tell the difference. The block is removed first in every case that expects a replant, because that is the
 * order {@code playerDestroy} uses and the one the handler relies on.
 */
public final class ReplanterTests {
    /** Where the crop grows, relative to the test's corner, with farmland one below. */
    private static final BlockPos CROP = new BlockPos(0, 2, 0);

    private ReplanterTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "replanter_plants_from_the_drops_first", ReplanterTests::plantsFromDrops);
        AeGameTest.register(event, "replanter_removes_a_spent_one_item_drop", ReplanterTests::removesAnEmptiedStack);
        AeGameTest.register(event, "replanter_falls_back_to_the_inventory", ReplanterTests::fallsBackToInventory);
        AeGameTest.register(event, "replanter_plants_nothing_without_a_seed", ReplanterTests::needsASeed);
        AeGameTest.register(event, "replanter_leaves_an_unripe_crop_alone", ReplanterTests::unripeIsLeftAlone);
        AeGameTest.register(event, "replanter_sneaking_breaks_without_replanting", ReplanterTests::sneakingSkips);
        AeGameTest.register(event, "replanter_does_nothing_without_the_enchantment",
            ReplanterTests::unenchantedDoesNothing);
        AeGameTest.register(event, "replanter_only_works_on_a_hoe", ReplanterTests::onlyAHoe);
        AeGameTest.register(event, "replanter_waits_for_a_block_that_is_still_standing",
            ReplanterTests::standingBlockIsUntouched);
        AeGameTest.register(event, "replanter_keeps_cocoa_on_its_log", ReplanterTests::cocoaKeepsItsFace);
        AeGameTest.register(event, "replanter_replants_nether_wart", ReplanterTests::netherWart);
        AeGameTest.register(event, "replanter_shields_the_seedling_from_its_planter", ReplanterTests::shieldsTheSeedling);
        AeGameTest.register(event, "replanter_never_shields_a_grown_crop", ReplanterTests::matureIsNeverShielded);
    }

    /** The crop's own seed is used, and the player's stock is not touched. */
    private static void plantsFromDrops(GameTestHelper helper) {
        farmland(helper);
        Player player = player(helper);
        player.getInventory().add(new ItemStack(Items.CARROT, 5));
        List<ItemEntity> drops = drops(helper, new ItemStack(Items.CARROT, 3));

        fire(helper, player, hoe(helper, true), grown(Blocks.CARROTS), drops);

        expectPlanted(helper, Blocks.CARROTS);
        if (drops.size() != 1 || drops.getFirst().getItem().getCount() != 2) {
            helper.fail(Component.literal("the seed should have come out of the drop, leaving 2 of 3, but the drops are "
                + drops));
        }
        expectCarried(helper, player, Items.CARROT, 5);
        helper.succeed();
    }

    /** A stack of exactly one is removed from the list, not left as an empty entity. */
    private static void removesAnEmptiedStack(GameTestHelper helper) {
        farmland(helper);
        List<ItemEntity> drops = drops(helper, new ItemStack(Items.CARROT, 1));

        fire(helper, player(helper), hoe(helper, true), grown(Blocks.CARROTS), drops);

        expectPlanted(helper, Blocks.CARROTS);
        if (!drops.isEmpty()) {
            helper.fail(Component.literal("a spent one-item drop was left in the list: " + drops));
        }
        helper.succeed();
    }

    /** Drops without a seed, inventory with some: the inventory pays. */
    private static void fallsBackToInventory(GameTestHelper helper) {
        farmland(helper);
        Player player = player(helper);
        player.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 4));
        List<ItemEntity> drops = drops(helper, new ItemStack(Items.WHEAT, 1));

        fire(helper, player, hoe(helper, true), grown(Blocks.WHEAT), drops);

        expectPlanted(helper, Blocks.WHEAT);
        expectCarried(helper, player, Items.WHEAT_SEEDS, 3);
        if (drops.size() != 1) {
            helper.fail(Component.literal("the wheat drop should be untouched, but the drops are " + drops));
        }
        helper.succeed();
    }

    /** No seed in the drops and none carried: nothing is planted, because nothing is free. */
    private static void needsASeed(GameTestHelper helper) {
        farmland(helper);
        Player player = player(helper);

        fire(helper, player, hoe(helper, true), grown(Blocks.WHEAT), drops(helper, new ItemStack(Items.WHEAT, 1)));

        expectEmpty(helper);
        helper.succeed();
    }

    /** An unripe crop is not replanted, and the seed that would have paid for it stays in the pocket. */
    private static void unripeIsLeftAlone(GameTestHelper helper) {
        farmland(helper);
        Player player = player(helper);
        player.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 4));

        fire(helper, player, hoe(helper, true), Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 6),
            drops(helper, new ItemStack(Items.WHEAT_SEEDS, 1)));

        expectEmpty(helper);
        expectCarried(helper, player, Items.WHEAT_SEEDS, 4);
        helper.succeed();
    }

    private static void sneakingSkips(GameTestHelper helper) {
        farmland(helper);
        Player player = player(helper);
        player.setShiftKeyDown(true);
        player.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 4));

        fire(helper, player, hoe(helper, true), grown(Blocks.WHEAT), drops(helper, new ItemStack(Items.WHEAT, 1)));

        expectEmpty(helper);
        expectCarried(helper, player, Items.WHEAT_SEEDS, 4);
        helper.succeed();
    }

    private static void unenchantedDoesNothing(GameTestHelper helper) {
        farmland(helper);
        Player player = player(helper);
        player.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 4));

        fire(helper, player, hoe(helper, false), grown(Blocks.WHEAT), drops(helper, new ItemStack(Items.WHEAT, 1)));

        expectEmpty(helper);
        expectCarried(helper, player, Items.WHEAT_SEEDS, 4);
        helper.succeed();
    }

    /** The enchantment component on an axe is inert: the tree half is not built, and this must not leak into it. */
    private static void onlyAHoe(GameTestHelper helper) {
        farmland(helper);
        Player player = player(helper);
        player.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 4));
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        axe.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.REPLANTER), 1);

        fire(helper, player, axe, grown(Blocks.WHEAT), drops(helper, new ItemStack(Items.WHEAT, 1)));

        expectEmpty(helper);
        helper.succeed();
    }

    /**
     * The block has not been removed yet, so planting would be undone: nothing is planted and no seed is taken.
     *
     * <p>Fired without clearing the position first, unlike every other case.
     */
    private static void standingBlockIsUntouched(GameTestHelper helper) {
        farmland(helper);
        Player player = player(helper);
        player.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 4));
        helper.setBlock(CROP, grown(Blocks.WHEAT));

        post(helper, player, hoe(helper, true), grown(Blocks.WHEAT), drops(helper, new ItemStack(Items.WHEAT, 1)));

        expectCarried(helper, player, Items.WHEAT_SEEDS, 4);
        if (!helper.getBlockState(CROP).is(Blocks.WHEAT)
                || helper.getBlockState(CROP).getValue(BlockStateProperties.AGE_7) != 7) {
            helper.fail(Component.literal("the standing crop was replaced: " + helper.getBlockState(CROP)));
        }
        helper.succeed();
    }

    /**
     * Cocoa comes back on the face it grew on.
     *
     * <p>A default cocoa state would face the wrong way, fail {@code canSurvive} and pop off, which is why the
     * seedling is the broken state with its age reset rather than a fresh one.
     */
    private static void cocoaKeepsItsFace(GameTestHelper helper) {
        helper.setBlock(CROP.north(), Blocks.JUNGLE_LOG);
        Player player = player(helper);
        BlockState grown = Blocks.COCOA.defaultBlockState()
            .setValue(BlockStateProperties.AGE_2, 2)
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);

        fire(helper, player, hoe(helper, true), grown, drops(helper, new ItemStack(Items.COCOA_BEANS, 3)));

        BlockState planted = helper.getBlockState(CROP);
        if (!planted.is(Blocks.COCOA)
                || planted.getValue(BlockStateProperties.AGE_2) != 0
                || planted.getValue(BlockStateProperties.HORIZONTAL_FACING) != Direction.NORTH) {
            helper.fail(Component.literal("cocoa should be back at age 0 facing north, but it is " + planted));
        }
        helper.succeed();
    }

    private static void netherWart(GameTestHelper helper) {
        helper.setBlock(CROP.below(), Blocks.SOUL_SAND);
        Player player = player(helper);

        fire(helper, player, hoe(helper, true),
            Blocks.NETHER_WART.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3),
            drops(helper, new ItemStack(Items.NETHER_WART, 2)));

        BlockState planted = helper.getBlockState(CROP);
        if (!planted.is(Blocks.NETHER_WART) || planted.getValue(BlockStateProperties.AGE_3) != 0) {
            helper.fail(Component.literal("nether wart should be replanted at age 0, but it is " + planted));
        }
        helper.succeed();
    }

    /**
     * The player who planted a seedling cannot break it for the grace window, and can afterwards.
     *
     * <p>A different player is not shielded, and neither is a mature crop, so the shield never keeps a field from
     * being cleared. The break is posted as {@code BreakBlockEvent}, the seam the shield listens to and what a
     * held attack button reaches every few ticks.
     */
    private static void shieldsTheSeedling(GameTestHelper helper) {
        farmland(helper);
        Player planter = player(helper);
        Player other = player(helper);
        if (planter.getUUID().equals(other.getUUID())) {
            helper.fail(Component.literal("the two mock players share a UUID, so this test cannot tell them apart"));
        }
        fire(helper, planter, hoe(helper, true), grown(Blocks.CARROTS), drops(helper, new ItemStack(Items.CARROT, 3)));
        expectPlanted(helper, Blocks.CARROTS);

        if (!breakAttempt(helper, planter).isCanceled()) {
            helper.fail(Component.literal("the planter broke the seedling straight after planting it"));
        }
        if (breakAttempt(helper, other).isCanceled()) {
            helper.fail(Component.literal("a different player was shielded from breaking the seedling"));
        }

        helper.runAfterDelay(AeReplanter.GRACE_TICKS + 2, () -> {
            if (breakAttempt(helper, planter).isCanceled()) {
                helper.fail(Component.literal("the shield outlasted its " + AeReplanter.GRACE_TICKS + " ticks"));
            }
            helper.succeed();
        });
    }

    /** A grown crop is never shielded, even inside the window. */
    private static void matureIsNeverShielded(GameTestHelper helper) {
        farmland(helper);
        Player planter = player(helper);
        fire(helper, planter, hoe(helper, true), grown(Blocks.CARROTS), drops(helper, new ItemStack(Items.CARROT, 3)));
        helper.setBlock(CROP, grown(Blocks.CARROTS));

        if (breakAttempt(helper, planter).isCanceled()) {
            helper.fail(Component.literal("a fully grown crop was shielded from the player who planted its neighbour"));
        }
        helper.succeed();
    }

    private static BreakBlockEvent breakAttempt(GameTestHelper helper, Player player) {
        return NeoForge.EVENT_BUS.post(new BreakBlockEvent(
            helper.getLevel(), helper.absolutePos(CROP), helper.getBlockState(CROP), player));
    }

    private static void farmland(GameTestHelper helper) {
        helper.setBlock(CROP.below(), Blocks.FARMLAND);
        helper.setBlock(CROP, Blocks.AIR);
    }

    private static BlockState grown(Block crop) {
        return crop.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7);
    }

    private static ItemStack hoe(GameTestHelper helper, boolean enchanted) {
        ItemStack hoe = new ItemStack(Items.DIAMOND_HOE);
        if (enchanted) {
            hoe.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(AeEnchantments.REPLANTER), 1);
        }
        return hoe;
    }

    private static Player player(GameTestHelper helper) {
        return helper.makeMockPlayer(GameType.SURVIVAL);
    }

    private static List<ItemEntity> drops(GameTestHelper helper, ItemStack... stacks) {
        BlockPos absolute = helper.absolutePos(CROP);
        List<ItemEntity> drops = new ArrayList<>();
        for (ItemStack stack : stacks) {
            drops.add(new ItemEntity(helper.getLevel(), absolute.getX() + 0.5, absolute.getY() + 0.5,
                absolute.getZ() + 0.5, stack));
        }
        return drops;
    }

    /** Breaks the crop the way {@code playerDestroy} does -- removed first -- and then posts its drops. */
    private static void fire(GameTestHelper helper, Player player, ItemStack tool, BlockState broken,
                             List<ItemEntity> drops) {
        helper.setBlock(CROP, Blocks.AIR);
        post(helper, player, tool, broken, drops);
    }

    private static void post(GameTestHelper helper, Player player, ItemStack tool, BlockState broken,
                             List<ItemEntity> drops) {
        NeoForge.EVENT_BUS.post(new BlockDropsEvent(
            helper.getLevel(), helper.absolutePos(CROP), broken, null, drops, player, tool));
    }

    private static void expectPlanted(GameTestHelper helper, Block crop) {
        BlockState state = helper.getBlockState(CROP);
        if (!state.is(crop) || state.getValue(BlockStateProperties.AGE_7) != 0) {
            helper.fail(Component.literal("expected " + crop + " planted at age 0, but the block is " + state));
        }
    }

    private static void expectEmpty(GameTestHelper helper) {
        if (!helper.getBlockState(CROP).isAir()) {
            helper.fail(Component.literal("nothing should have been planted, but the block is "
                + helper.getBlockState(CROP)));
        }
    }

    private static void expectCarried(GameTestHelper helper, Player player, Item item, int expected) {
        int carried = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) {
                carried += stack.getCount();
            }
        }
        if (carried != expected) {
            helper.fail(Component.literal("the player should carry " + expected + " of " + item + " but has " + carried));
        }
    }
}
