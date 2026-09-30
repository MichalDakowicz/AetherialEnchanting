package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;

/**
 * Does Harvester take the ripe crops in its square, leave the rest, and cost the hoe nothing?
 *
 * <p>{@code HarvestAreaTest} proves the squares. These cases prove the wiring: that a right-click reaches the
 * handler at all, that it composes with Replanter through the drops event and does not fight Furrow for the same
 * click, and that the hoe's durability is untouched. Each drives the same two calls a real click makes, in the same
 * order — {@code ItemStack.onItemUseFirst}, then {@code useOn} if that passed — so a phase mistake in the handler
 * fails here rather than at a keyboard.
 *
 * <p>The field is nine by nine, the widest square, on farmland one block below the crops. Drops are asserted
 * only at the centre column, on the structure's own chunk, for the reason {@code UtilityPowerTests} gives: an
 * entity query cannot see a neighbouring chunk on every run.
 */
public final class HarvesterTests {
    /** The middle of the field, at the crops' layer. Farmland is one below. */
    private static final BlockPos CENTRE = new BlockPos(0, 2, 0);

    /** How far the field reaches: the widest square's half-width, so a level III click covers all of it. */
    private static final int REACH = 4;

    private HarvesterTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "harvester_level_one_takes_a_three_by_three", HarvesterTests::levelOne);
        AeGameTest.register(event, "harvester_level_two_takes_a_five_by_five", HarvesterTests::levelTwo);
        AeGameTest.register(event, "harvester_level_three_takes_a_nine_by_nine", HarvesterTests::levelThree);
        AeGameTest.register(event, "harvester_leaves_unripe_crops_standing", HarvesterTests::leavesUnripe);
        AeGameTest.register(event, "harvester_costs_the_hoe_nothing", HarvesterTests::costsNothing);
        AeGameTest.register(event, "harvester_drops_what_the_crop_drops", HarvesterTests::dropsTheCrop);
        AeGameTest.register(event, "harvester_replants_with_replanter", HarvesterTests::replantsWithReplanter);
        AeGameTest.register(event, "harvester_leaves_the_ground_bare_without_replanter",
            HarvesterTests::bareWithoutReplanter);
        AeGameTest.register(event, "harvester_works_from_the_soil_under_a_crop", HarvesterTests::fromTheSoil);
        AeGameTest.register(event, "harvester_beats_a_sweet_berry_bushs_own_pick", HarvesterTests::beatsTheBerryBushPick);
        AeGameTest.register(event, "harvester_sneaking_does_nothing", HarvesterTests::sneakingDoesNothing);
        AeGameTest.register(event, "harvester_does_nothing_without_the_enchantment", HarvesterTests::unenchanted);
        AeGameTest.register(event, "harvester_passes_when_nothing_is_ripe", HarvesterTests::nothingRipe);
        AeGameTest.register(event, "harvester_ignores_a_click_that_is_not_on_a_crop", HarvesterTests::notACrop);
        AeGameTest.register(event, "harvester_creative_removes_without_dropping", HarvesterTests::creativeDropsNothing);
        AeGameTest.register(event, "harvester_and_furrow_share_a_hoe_on_crops", HarvesterTests::sharesAHoeOnCrops);
        AeGameTest.register(event, "harvester_and_furrow_share_a_hoe_on_dirt", HarvesterTests::sharesAHoeOnDirt);
    }

    private static void levelOne(GameTestHelper helper) {
        field(helper, 7);
        click(helper, hoe(helper, 1), CENTRE);
        expectClearedWithin(helper, 1);
        helper.succeed();
    }

    private static void levelTwo(GameTestHelper helper) {
        field(helper, 7);
        click(helper, hoe(helper, 2), CENTRE);
        expectClearedWithin(helper, 2);
        helper.succeed();
    }

    /** The whole field, and the jump from 5x5 that is the point of the level. */
    private static void levelThree(GameTestHelper helper) {
        field(helper, 7);
        click(helper, hoe(helper, 3), CENTRE);
        expectClearedWithin(helper, 4);
        helper.succeed();
    }

    /** Ripe crops go, and an unripe one beside them is left to grow. */
    private static void leavesUnripe(GameTestHelper helper) {
        field(helper, 7);
        BlockPos young = CENTRE.offset(1, 0, 0);
        helper.setBlock(young, wheat(3));

        click(helper, hoe(helper, 1), CENTRE);

        BlockState left = helper.getBlockState(young);
        if (!left.is(Blocks.WHEAT) || left.getValue(BlockStateProperties.AGE_7) != 3) {
            helper.fail(Component.literal("the unripe crop should stand at age 3, but the block is " + left));
        }
        if (!helper.getBlockState(CENTRE).isAir()) {
            helper.fail(Component.literal("the ripe crop beside it should have gone, but the block is "
                + helper.getBlockState(CENTRE)));
        }
        helper.succeed();
    }

    /** The user's rule: harvesting wears nothing, however many crops it takes. */
    private static void costsNothing(GameTestHelper helper) {
        field(helper, 7);
        ItemStack hoe = hoe(helper, 3);

        click(helper, hoe, CENTRE);

        if (hoe.getDamageValue() != 0) {
            helper.fail(Component.literal("harvesting wore the hoe by " + hoe.getDamageValue()));
        }
        expectClearedWithin(helper, 4);
        helper.succeed();
    }

    /** Broken with the real tool, so the crop pays out as it would by hand. */
    private static void dropsTheCrop(GameTestHelper helper) {
        farmland(helper);
        helper.setBlock(CENTRE, wheat(7));

        click(helper, hoe(helper, 1), CENTRE);

        BlockPos absolute = helper.absolutePos(CENTRE);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(absolute).inflate(1.5));
        if (drops.stream().noneMatch(drop -> drop.getItem().is(Items.WHEAT))) {
            helper.fail(Component.literal("a ripe wheat crop dropped no wheat: " + drops));
        }
        helper.succeed();
    }

    /** With Replanter on the same hoe the crop is planted straight back, paid for from the inventory. */
    private static void replantsWithReplanter(GameTestHelper helper) {
        farmland(helper);
        helper.setBlock(CENTRE, wheat(7));
        Player player = player(helper);
        player.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 5));
        ItemStack hoe = hoe(helper, 1);
        hoe.enchant(enchantment(helper, AeEnchantments.REPLANTER), 1);

        click(helper, player, hoe, CENTRE);

        BlockState planted = helper.getBlockState(CENTRE);
        if (!planted.is(Blocks.WHEAT) || planted.getValue(BlockStateProperties.AGE_7) != 0) {
            helper.fail(Component.literal("Replanter should have planted wheat at age 0, but the block is " + planted));
        }
        helper.succeed();
    }

    private static void bareWithoutReplanter(GameTestHelper helper) {
        farmland(helper);
        helper.setBlock(CENTRE, wheat(7));
        Player player = player(helper);
        player.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 5));

        click(helper, player, hoe(helper, 1), CENTRE);

        if (!helper.getBlockState(CENTRE).isAir()) {
            helper.fail(Component.literal("nothing should replant without Replanter, but the block is "
                + helper.getBlockState(CENTRE)));
        }
        helper.succeed();
    }

    /** Clicking the farmland a crop stands on is as good as clicking the crop. */
    private static void fromTheSoil(GameTestHelper helper) {
        field(helper, 7);
        click(helper, hoe(helper, 1), CENTRE.below());
        expectClearedWithin(helper, 1);
        helper.succeed();
    }

    /**
     * A ripe sweet berry bush answers a right-click by picking its berries and standing on at age 1. Harvester
     * takes the bush whole instead, which it can only do by running before the block's own use.
     */
    private static void beatsTheBerryBushPick(GameTestHelper helper) {
        helper.setBlock(CENTRE.below(), Blocks.DIRT);
        helper.setBlock(CENTRE, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3));

        click(helper, hoe(helper, 1), CENTRE);

        if (!helper.getBlockState(CENTRE).isAir()) {
            helper.fail(Component.literal("the bush should have been harvested whole, but the block is "
                + helper.getBlockState(CENTRE)));
        }
        helper.succeed();
    }

    private static void sneakingDoesNothing(GameTestHelper helper) {
        field(helper, 7);
        Player player = player(helper);
        player.setShiftKeyDown(true);

        InteractionResult result = click(helper, player, hoe(helper, 3), CENTRE);

        expectNothingTaken(helper, result);
        helper.succeed();
    }

    private static void unenchanted(GameTestHelper helper) {
        field(helper, 7);
        InteractionResult result = click(helper, hoe(helper, 0), CENTRE);
        expectNothingTaken(helper, result);
        helper.succeed();
    }

    /** A click on a field with nothing ripe behaves as it always did: no result, nothing changed. */
    private static void nothingRipe(GameTestHelper helper) {
        field(helper, 4);
        InteractionResult result = click(helper, hoe(helper, 3), CENTRE);
        if (result.consumesAction()) {
            helper.fail(Component.literal("a click that harvested nothing should not consume the action"));
        }
        helper.succeed();
    }

    /** Stone under the click and no crop above it: not Harvester's business. */
    private static void notACrop(GameTestHelper helper) {
        field(helper, 7);
        BlockPos stone = CENTRE.north(6);
        helper.setBlock(stone, Blocks.STONE);

        InteractionResult result = click(helper, hoe(helper, 3), stone);

        expectNothingTaken(helper, result);
        helper.succeed();
    }

    /** Vanilla removes a crop for a creative player without dropping anything; so does this. */
    private static void creativeDropsNothing(GameTestHelper helper) {
        farmland(helper);
        helper.setBlock(CENTRE, wheat(7));
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
        ItemStack hoe = hoe(helper, 1);
        hoe.enchant(enchantment(helper, AeEnchantments.REPLANTER), 1);
        player.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 5));

        click(helper, player, hoe, CENTRE);

        BlockPos absolute = helper.absolutePos(CENTRE);
        if (!helper.getBlockState(CENTRE).isAir()) {
            helper.fail(Component.literal("the crop should be gone, but the block is " + helper.getBlockState(CENTRE)));
        }
        if (!helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(1.5)).isEmpty()) {
            helper.fail(Component.literal("a creative player's harvest should drop nothing"));
        }
        helper.succeed();
    }

    /**
     * One hoe, both enchantments: a click on a ripe crop harvests and does not till.
     *
     * <p>They both act on a hoe's right-click, so this pins that neither takes the other's. It was written to
     * catch Harvester and Furrow sharing a phase, and the mutation that moved Harvester into Furrow's did not fail
     * it -- Furrow's own nested use gives Harvester a turn -- so it guards the composition, not the phase.
     */
    private static void sharesAHoeOnCrops(GameTestHelper helper) {
        field(helper, 7);
        ItemStack hoe = hoe(helper, 1);
        hoe.enchant(enchantment(helper, AeEnchantments.FURROW), 2);

        click(helper, hoe, CENTRE);

        expectClearedWithin(helper, 1);
        if (!helper.getBlockState(CENTRE.below()).is(Blocks.FARMLAND) || hoe.getDamageValue() != 0) {
            helper.fail(Component.literal("Furrow should not have acted on a click Harvester took; the hoe is at "
                + hoe.getDamageValue() + " wear"));
        }
        helper.succeed();
    }

    /** The other half of the same hoe: on bare dirt Harvester stands aside and Furrow tills its 3x3. */
    private static void sharesAHoeOnDirt(GameTestHelper helper) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                helper.setBlock(CENTRE.offset(x, -1, z), Blocks.DIRT);
                helper.setBlock(CENTRE.offset(x, 0, z), Blocks.AIR);
            }
        }
        ItemStack hoe = hoe(helper, 1);
        hoe.enchant(enchantment(helper, AeEnchantments.FURROW), 2);

        click(helper, hoe, CENTRE.below());

        int tilled = 0;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (helper.getBlockState(CENTRE.offset(x, -1, z)).is(Blocks.FARMLAND)) {
                    tilled++;
                }
            }
        }
        if (tilled != 9 || hoe.getDamageValue() != 9) {
            helper.fail(Component.literal("Furrow should have tilled nine blocks for nine wear, but tilled "
                + tilled + " for " + hoe.getDamageValue()));
        }
        helper.succeed();
    }

    /** Farmland under the whole field, with no crops yet. */
    private static void farmland(GameTestHelper helper) {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                helper.setBlock(CENTRE.offset(x, -1, z), Blocks.FARMLAND);
                helper.setBlock(CENTRE.offset(x, 0, z), Blocks.AIR);
            }
        }
    }

    /** Wheat at one age across the whole field. */
    private static void field(GameTestHelper helper, int age) {
        farmland(helper);
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                helper.setBlock(CENTRE.offset(x, 0, z), wheat(age));
            }
        }
    }

    private static BlockState wheat(int age) {
        return Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, age);
    }

    private static net.minecraft.core.Holder<Enchantment> enchantment(GameTestHelper helper,
                                                                     ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static ItemStack hoe(GameTestHelper helper, int harvesterLevel) {
        ItemStack hoe = new ItemStack(Items.DIAMOND_HOE);
        if (harvesterLevel > 0) {
            hoe.enchant(enchantment(helper, AeEnchantments.HARVESTER), harvesterLevel);
        }
        return hoe;
    }

    private static Player player(GameTestHelper helper) {
        return helper.makeMockPlayer(GameType.SURVIVAL);
    }

    private static InteractionResult click(GameTestHelper helper, ItemStack hoe, BlockPos relative) {
        return click(helper, player(helper), hoe, relative);
    }

    /**
     * Right-clicks the top of a block in the order {@code ServerPlayerGameMode.useItemOn} uses: the item's first
     * phase, then the block's own use with the item and without it, then the item's ordinary use.
     *
     * <p>The block's own use is in the sequence on purpose. A sweet berry bush answers a right-click by picking
     * its berries and returning success, which ends the interaction before the item's last phase is reached;
     * a click that skipped straight from the first phase to the last would never notice a handler in the wrong
     * one.
     */
    private static InteractionResult click(GameTestHelper helper, Player player, ItemStack hoe, BlockPos relative) {
        BlockPos absolute = helper.absolutePos(relative);
        player.setItemInHand(InteractionHand.MAIN_HAND, hoe);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
        UseOnContext context = new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, hoe, hit);

        InteractionResult first = hoe.onItemUseFirst(context);
        if (first != InteractionResult.PASS) {
            return first;
        }

        BlockState state = helper.getLevel().getBlockState(absolute);
        InteractionResult onBlock = state.useItemOn(hoe, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        if (onBlock.consumesAction()) {
            return onBlock;
        }
        if (onBlock instanceof InteractionResult.TryEmptyHandInteraction) {
            InteractionResult bare = state.useWithoutItem(helper.getLevel(), player, hit);
            if (bare.consumesAction()) {
                return bare;
            }
        }
        return hoe.useOn(context);
    }

    /** Every column within the half-width is clear, and every one outside it still holds ripe wheat. */
    private static void expectClearedWithin(GameTestHelper helper, int half) {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                BlockState state = helper.getBlockState(CENTRE.offset(x, 0, z));
                boolean inside = Math.abs(x) <= half && Math.abs(z) <= half;
                if (inside && !state.isAir()) {
                    helper.fail(Component.literal("(" + x + ", " + z + ") is inside the square and should have been "
                        + "harvested, but the block is " + state));
                }
                if (!inside && !state.is(Blocks.WHEAT)) {
                    helper.fail(Component.literal("(" + x + ", " + z + ") is outside the square and should stand, "
                        + "but the block is " + state));
                }
            }
        }
    }

    private static void expectNothingTaken(GameTestHelper helper, InteractionResult result) {
        if (result.consumesAction()) {
            helper.fail(Component.literal("the click should have done nothing, but it consumed the action"));
        }
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                if (helper.getBlockState(CENTRE.offset(x, 0, z)).isAir()) {
                    helper.fail(Component.literal("a crop at (" + x + ", " + z + ") was taken"));
                }
            }
        }
    }
}
