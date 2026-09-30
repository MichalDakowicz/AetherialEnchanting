package aetherial.gametest;

import java.util.function.DoubleSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import aetherial.enchant.AeBacklashDice;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeReplanter;
import aetherial.enchant.AeTimberDice;
import aetherial.enchant.AeTreeSapling;
import aetherial.enchant.BacklashEffects;
import aetherial.integrity.AeIntegrity;

/**
 * Does Timber fell a real tree, only a real tree, and leave the right things behind it?
 *
 * <p>{@code TimberChanceTest} and {@code TimberTreeTest} prove the numbers and the check. These prove the wiring,
 * including the seams that only a world can show: that felling is one wear per log and stops with the axe, that a
 * house of logs and leaves a player placed is left alone, that the leaves really do come down quickly, that a
 * slipped level V fells nothing, and that Replanter plants the species the tree's own leaves name.
 *
 * <p>Each case posts {@code BreakBlockEvent}, the seam Timber listens to and the one a real break reaches first.
 * The event fires <i>before</i> the game breaks the struck log, so a case that wants what the world looks like
 * afterwards removes it by hand, as the game would. The fell roll is held with {@link AeTimberDice} and put back
 * in a {@code finally}; the backlash dice sit at {@code NEVER} for every case unless one says otherwise.
 *
 * <p>The tree is a five-log trunk from y = 2 to 6 on one dirt block, with a crown of natural leaves around the
 * top three logs and a cap. It stays inside the test's padding on every side.
 */
public final class TimberTests {
    private static final BlockPos BASE = new BlockPos(0, 2, 0);
    private static final int TRUNK = 5;

    private TimberTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "timber_fells_the_tree_at_one_wear_per_log", TimberTests::fells);
        AeGameTest.register(event, "timber_misses_leave_the_tree_alone", TimberTests::misses);
        AeGameTest.register(event, "timber_five_is_certain_and_four_is_not", TimberTests::certaintyIsFive);
        AeGameTest.register(event, "timber_stops_when_the_axe_breaks_nearest_first", TimberTests::stopsWhenBroken);
        AeGameTest.register(event, "timber_reserves_the_last_wear_for_the_struck_log", TimberTests::lastPoint);
        AeGameTest.register(event, "timber_requires_three_distinct_natural_leaves", TimberTests::threeLeaves);
        AeGameTest.register(event, "timber_creative_fells_without_wear_or_drops", TimberTests::creative);
        AeGameTest.register(event, "timber_on_a_pickaxe_fells_nothing", TimberTests::onlyAxes);
        AeGameTest.register(event, "timber_refuses_logs_with_no_leaves", TimberTests::refusesAHouse);
        AeGameTest.register(event, "timber_refuses_leaves_a_player_placed", TimberTests::refusesPlacedLeaves);
        AeGameTest.register(event, "timber_leaves_another_kind_of_log_standing", TimberTests::otherLogsStand);
        AeGameTest.register(event, "timber_sneaking_cuts_one_log", TimberTests::sneakingCutsOne);
        AeGameTest.register(event, "timber_does_nothing_without_the_enchantment", TimberTests::unenchanted);
        AeGameTest.register(event, "timber_five_slips_when_it_backlashes", TimberTests::slipsAtFive);
        AeGameTest.register(event, "timber_four_never_backlashes", TimberTests::fourIsSafe);
        AeGameTest.register(event, "timber_leaves_decay_quickly_but_placed_ones_stay", 200, TimberTests::leavesDecay);
        AeGameTest.register(event, "timber_keeps_leaves_supported_by_a_neighbouring_tree", 200,
            TimberTests::supportedLeavesStay);
        AeGameTest.register(event, "timber_with_replanter_plants_the_trees_own_sapling", 100,
            TimberTests::replantsTheSpecies);
        AeGameTest.register(event, "timber_replants_nothing_without_a_sapling", 100, TimberTests::needsASapling);
        AeGameTest.register(event, "replanter_alone_on_an_axe_plants_nothing", 100, TimberTests::replanterNeedsTimber);
        AeGameTest.register(event, "timber_replanted_sapling_is_shielded_from_its_planter", 100,
            TimberTests::saplingIsShielded);
        AeGameTest.register(event, "tree_sapling_is_read_from_the_leaves", TimberTests::readsTheLeaves);
        AeGameTest.register(event, "timber_replanter_uses_offhand_and_refuses_unsuitable_soil",
            TimberTests::plantingRules);
    }

    private static void fells(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        ItemStack axe = axe(helper, 2);

        Player player = player(helper);
        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe, BASE.above(2)));

        for (int y = 0; y < TRUNK; y++) {
            boolean struck = y == 2;
            boolean standing = helper.getBlockState(BASE.above(y)).is(Blocks.OAK_LOG);
            if (struck != standing) {
                helper.fail(Component.literal("log " + y + (struck ? " should be left for the game to break"
                    : " should have been felled")));
            }
        }
        // Four extra logs, one point each. The struck one is wear the game charges when it breaks it.
        if (axe.getDamageValue() != TRUNK - 1) {
            helper.fail(Component.literal("felling should wear one per log, " + (TRUNK - 1) + ", but wore "
                + axe.getDamageValue()));
        }
        if (logDrops(helper) != TRUNK - 1) {
            helper.fail(Component.literal("every extra log should drop once, but got " + logDrops(helper)));
        }
        finishStruck(helper, player, axe, BASE.above(2));
        if (axe.getDamageValue() != TRUNK || logDrops(helper) != TRUNK) {
            helper.fail(Component.literal("including the struck log, five logs must cost five wear and drop five logs"));
        }
        helper.succeed();
    }

    private static void misses(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        ItemStack axe = axe(helper, 4);

        withFell(AeTimberDice.NEVER, () -> strike(helper, player(helper), axe, BASE.above(2)));

        expectTrunkStanding(helper, Blocks.OAK_LOG);
        if (axe.getDamageValue() != 0) {
            helper.fail(Component.literal("a missed roll wore the axe by " + axe.getDamageValue()));
        }
        helper.succeed();
    }

    /** A roll of 0.9999 fells at V, which is certainty, and not at IV, which is 80 per cent. */
    private static void certaintyIsFive(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        DoubleSupplier nearlyOne = () -> 0.9999;

        withFell(nearlyOne, () -> strike(helper, player(helper), axe(helper, 4), BASE.above(2)));
        expectTrunkStanding(helper, Blocks.OAK_LOG);

        withFell(nearlyOne, () -> strike(helper, player(helper), axe(helper, 5), BASE.above(2)));
        if (!helper.getBlockState(BASE).isAir()) {
            helper.fail(Component.literal("level V should fell on any roll below 1.0, but the base log stands"));
        }
        helper.succeed();
    }

    /**
     * An axe with three points left fells two logs nearest the cut and reserves one for vanilla's cut.
     *
     * <p>From the log at height 2 the nearest are heights 1 and 3, then 0 and 4. A dying axe must not finish
     * the fell for free.
     */
    private static void stopsWhenBroken(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        ItemStack axe = axe(helper, 2);
        axe.setDamageValue(axe.getMaxDamage() - 3);
        Player player = player(helper);

        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe, BASE.above(2)));

        if (!helper.getBlockState(BASE.above(1)).isAir() || !helper.getBlockState(BASE.above(3)).isAir()) {
            helper.fail(Component.literal("the two logs nearest the cut should have gone first"));
        }
        if (!helper.getBlockState(BASE).is(Blocks.OAK_LOG) || !helper.getBlockState(BASE.above(4)).is(Blocks.OAK_LOG)) {
            helper.fail(Component.literal("the axe broke, so the far logs should still stand"));
        }
        if (axe.isEmpty() || axe.getMaxDamage() - axe.getDamageValue() != 1) {
            helper.fail(Component.literal("one point must remain for vanilla's original cut"));
        }
        finishStruck(helper, player, axe, BASE.above(2));
        if (!axe.isEmpty() || logDrops(helper) != 3) {
            helper.fail(Component.literal("three durability should break the axe after three logs with three drops"));
        }
        helper.succeed();
    }

    private static void lastPoint(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        ItemStack axe = axe(helper, 5);
        axe.setDamageValue(axe.getMaxDamage() - 1);
        Player player = player(helper);
        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe, BASE.above(2)));
        expectTrunkStanding(helper, Blocks.OAK_LOG);
        finishStruck(helper, player, axe, BASE.above(2));
        if (!axe.isEmpty() || logDrops(helper) != 1) {
            helper.fail(Component.literal("an axe's last point must buy only the original log, with its drop"));
        }
        helper.succeed();
    }

    private static void threeLeaves(GameTestHelper helper) {
        for (int y = 0; y < TRUNK; y++) {
            helper.setBlock(BASE.above(y), Blocks.OAK_LOG);
        }
        BlockState leaf = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1);
        helper.setBlock(BASE.above(4).east(), leaf);
        helper.setBlock(BASE.above(4).west(), leaf);
        Player player = player(helper);
        ItemStack axe = axe(helper, 5);
        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe, BASE.above(2)));
        expectTrunkStanding(helper, Blocks.OAK_LOG);
        helper.setBlock(BASE.above(4).north(), leaf);
        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe, BASE.above(2)));
        if (!helper.getBlockState(BASE).isAir()) {
            helper.fail(Component.literal("exactly three natural leaves should qualify the tree"));
        }
        helper.succeed();
    }

    private static void creative(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        Player player = helper.makeMockServerPlayer(GameType.CREATIVE);
        ItemStack axe = axe(helper, 4);
        axe.setDamageValue(axe.getMaxDamage() - 1);
        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe, BASE.above(2)));
        if (!helper.getBlockState(BASE).isAir() || logDrops(helper) != 0
                || axe.getMaxDamage() - axe.getDamageValue() != 1) {
            helper.fail(Component.literal("creative felling must remove extras without wear or drops"));
        }
        helper.succeed();
    }

    private static void onlyAxes(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        pickaxe.enchant(enchantment(helper, AeEnchantments.TIMBER), 4);
        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player(helper), pickaxe, BASE.above(2)));
        expectTrunkStanding(helper, Blocks.OAK_LOG);
        helper.succeed();
    }

    /** Logs and nothing else: a house, not a tree. */
    private static void refusesAHouse(GameTestHelper helper) {
        helper.setBlock(BASE.below(), Blocks.DIRT);
        for (int y = 0; y < TRUNK; y++) {
            helper.setBlock(BASE.above(y), Blocks.OAK_LOG);
        }

        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player(helper), axe(helper, 5), BASE.above(2)));

        expectTrunkStanding(helper, Blocks.OAK_LOG);
        helper.succeed();
    }

    /** A crown of leaves a player placed is persistent, so none of it counts. */
    private static void refusesPlacedLeaves(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, true);

        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player(helper), axe(helper, 5), BASE.above(2)));

        expectTrunkStanding(helper, Blocks.OAK_LOG);
        helper.succeed();
    }

    /** A different kind of log against the trunk is not part of this tree. */
    private static void otherLogsStand(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        BlockPos spruce = BASE.above(2).east(1).south(1);
        helper.setBlock(spruce, Blocks.SPRUCE_LOG);

        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player(helper), axe(helper, 5), BASE.above(2)));

        if (!helper.getBlockState(spruce).is(Blocks.SPRUCE_LOG)) {
            helper.fail(Component.literal("a spruce log against an oak tree was felled with it"));
        }
        if (!helper.getBlockState(BASE).isAir()) {
            helper.fail(Component.literal("the oak tree itself should have been felled"));
        }
        helper.succeed();
    }

    private static void sneakingCutsOne(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        Player player = player(helper);
        player.setShiftKeyDown(true);

        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe(helper, 5), BASE.above(2)));

        expectTrunkStanding(helper, Blocks.OAK_LOG);
        helper.succeed();
    }

    private static void unenchanted(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);

        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player(helper), axe(helper, 0), BASE.above(2)));

        expectTrunkStanding(helper, Blocks.OAK_LOG);
        helper.succeed();
    }

    /** Level V is over its cap of four, so a backlash cancels the break before Timber sees it. */
    private static void slipsAtFive(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        ItemStack axe = axe(helper, 5);
        AeIntegrity.ensurePool(axe, 40);
        Player player = player(helper);
        BreakBlockEvent[] posted = new BreakBlockEvent[1];

        withBacklash(AeBacklashDice.ALWAYS, () ->
            withFell(AeTimberDice.ALWAYS, () -> posted[0] = strike(helper, player, axe, BASE.above(2))));

        if (!posted[0].isCanceled()) {
            helper.fail(Component.literal("a backlash should have cancelled the break"));
        }
        expectTrunkStanding(helper, Blocks.OAK_LOG);
        var fatigue = player.getEffect(MobEffects.MINING_FATIGUE);
        if (fatigue == null || fatigue.getAmplifier() != BacklashEffects.SLIP_FATIGUE_AMPLIFIER
                || axe.getDamageValue() != BacklashEffects.SLIP_TOOL_DAMAGE
                || AeIntegrity.on(axe).orElseThrow().current() >= 40 || logDrops(helper) != 0) {
            helper.fail(Component.literal("Timber V must spend integrity and apply the mining slip without drops"));
        }
        helper.succeed();
    }

    /** IV is the top of the base range, not past it, so even a forced backlash roll leaves it alone. */
    private static void fourIsSafe(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        BreakBlockEvent[] posted = new BreakBlockEvent[1];

        withBacklash(AeBacklashDice.ALWAYS, () ->
            withFell(AeTimberDice.ALWAYS, () -> posted[0] = strike(helper, player(helper), axe(helper, 4), BASE.above(2))));

        if (posted[0].isCanceled()) {
            helper.fail(Component.literal("level IV is at the cap and should never backlash"));
        }
        if (!helper.getBlockState(BASE).isAir()) {
            helper.fail(Component.literal("level IV with a certain roll should have felled the tree"));
        }
        helper.succeed();
    }

    /**
     * The canopy comes down in a moment, and a leaf a player placed beside it is never touched.
     *
     * <p>The struck log is removed by hand after the event, as the game would, so the last support is gone.
     */
    private static void leavesDecay(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        BlockPos placed = BASE.above(5).east(2);
        helper.setBlock(placed, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));

        ItemStack axe = axe(helper, 2);
        axe.enchant(enchantment(helper, Enchantments.SILK_TOUCH), 1);
        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player(helper), axe, BASE.above(2)));
        helper.setBlock(BASE.above(2), Blocks.AIR);

        helper.runAfterDelay(100, () -> {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    for (int y = 5; y <= 7; y++) {
                        if (helper.getBlockState(BASE.offset(x, y - 2, z)).is(Blocks.OAK_LEAVES)) {
                            helper.fail(Component.literal("a leaf at (" + x + ", " + y + ", " + z
                                + ") survived a felled tree's decay"));
                        }
                    }
                }
            }
            if (!helper.getBlockState(placed).is(Blocks.OAK_LEAVES)) {
                helper.fail(Component.literal("a leaf a player placed was decayed with the tree"));
            }
            if (helper.getLevel().getEntitiesOfClass(ItemEntity.class, treeBox(helper)).stream()
                    .anyMatch(drop -> drop.getItem().is(Items.OAK_LEAVES))) {
                helper.fail(Component.literal("Silk Touch on the axe must not produce leaf blocks during decay"));
            }
            helper.succeed();
        });
    }

    private static void supportedLeavesStay(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        BlockPos supported = BASE.above(4).east();
        helper.setBlock(supported.east(), Blocks.SPRUCE_LOG);
        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player(helper), axe(helper, 2), BASE.above(2)));
        helper.setBlock(BASE.above(2), Blocks.AIR);
        helper.runAfterDelay(100, () -> {
            if (!helper.getBlockState(supported).is(Blocks.OAK_LEAVES)) {
                helper.fail(Component.literal("a leaf still supported by another tree must not decay"));
            }
            helper.succeed();
        });
    }

    /** Birch leaves name a birch sapling; the oak sapling in the same pocket is not touched. */
    private static void replantsTheSpecies(GameTestHelper helper) {
        tree(helper, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, false);
        Player player = player(helper);
        // Slot zero becomes the axe in strike(); seeds belong in other slots or the trigger overwrites them.
        player.getInventory().setItem(1, new ItemStack(Items.OAK_SAPLING, 3));
        player.getInventory().setItem(2, new ItemStack(Items.BIRCH_SAPLING, 2));
        ItemStack axe = axe(helper, 2);
        axe.enchant(enchantment(helper, AeEnchantments.REPLANTER), 1);

        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe, BASE.above(2)));
        helper.setBlock(BASE.above(2), Blocks.AIR);

        helper.runAfterDelay(4, () -> {
            if (!helper.getBlockState(BASE).is(Blocks.BIRCH_SAPLING)) {
                helper.fail(Component.literal("a birch sapling should stand where the tree did, but the block is "
                    + helper.getBlockState(BASE)));
            }
            expectCarried(helper, player, Items.BIRCH_SAPLING, 1);
            expectCarried(helper, player, Items.OAK_SAPLING, 3);
            helper.succeed();
        });
    }

    private static void needsASapling(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        Player player = player(helper);
        // Only the wrong species: nothing may be planted, because nothing is free and nothing is substituted.
        player.getInventory().setItem(1, new ItemStack(Items.SPRUCE_SAPLING, 3));
        ItemStack axe = axe(helper, 2);
        axe.enchant(enchantment(helper, AeEnchantments.REPLANTER), 1);

        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe, BASE.above(2)));
        helper.setBlock(BASE.above(2), Blocks.AIR);

        helper.runAfterDelay(4, () -> {
            if (!helper.getBlockState(BASE).isAir()) {
                helper.fail(Component.literal("nothing should have been planted, but the block is "
                    + helper.getBlockState(BASE)));
            }
            expectCarried(helper, player, Items.SPRUCE_SAPLING, 3);
            helper.succeed();
        });
    }

    /** Replanter on an axe does nothing by itself: the tree half is Timber's to trigger. */
    private static void replanterNeedsTimber(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        Player player = player(helper);
        player.getInventory().setItem(1, new ItemStack(Items.OAK_SAPLING, 3));
        ItemStack axe = axe(helper, 0);
        axe.enchant(enchantment(helper, AeEnchantments.REPLANTER), 1);

        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe, BASE.above(2)));
        helper.setBlock(BASE.above(2), Blocks.AIR);
        helper.setBlock(BASE, Blocks.AIR);

        helper.runAfterDelay(4, () -> {
            if (!helper.getBlockState(BASE).isAir()) {
                helper.fail(Component.literal("an axe with only Replanter planted " + helper.getBlockState(BASE)));
            }
            helper.succeed();
        });
    }

    /** The sapling shares the crop seedling's shield: its planter cannot break it straight away. */
    private static void saplingIsShielded(GameTestHelper helper) {
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        Player player = player(helper);
        player.getInventory().setItem(1, new ItemStack(Items.OAK_SAPLING, 2));
        ItemStack axe = axe(helper, 2);
        axe.enchant(enchantment(helper, AeEnchantments.REPLANTER), 1);

        withFell(AeTimberDice.ALWAYS, () -> strike(helper, player, axe, BASE.above(2)));
        helper.setBlock(BASE.above(2), Blocks.AIR);

        helper.runAfterDelay(4, () -> {
            if (!helper.getBlockState(BASE).is(Blocks.OAK_SAPLING)) {
                helper.fail(Component.literal("the shield test requires a planted sapling first"));
            }
            BreakBlockEvent attempt = NeoForge.EVENT_BUS.post(new BreakBlockEvent(
                helper.getLevel(), helper.absolutePos(BASE), helper.getBlockState(BASE), player));
            if (!attempt.isCanceled()) {
                helper.fail(Component.literal("the planter broke the sapling straight after planting it"));
            }
            helper.succeed();
        });
    }

    /** Every vanilla tree names its sapling through its leaves, and mangrove names its propagule. */
    private static void readsTheLeaves(GameTestHelper helper) {
        Object[][] expected = {
            {Blocks.OAK_LEAVES, Items.OAK_SAPLING},
            {Blocks.SPRUCE_LEAVES, Items.SPRUCE_SAPLING},
            {Blocks.BIRCH_LEAVES, Items.BIRCH_SAPLING},
            {Blocks.JUNGLE_LEAVES, Items.JUNGLE_SAPLING},
            {Blocks.ACACIA_LEAVES, Items.ACACIA_SAPLING},
            {Blocks.DARK_OAK_LEAVES, Items.DARK_OAK_SAPLING},
            {Blocks.PALE_OAK_LEAVES, Items.PALE_OAK_SAPLING},
            {Blocks.CHERRY_LEAVES, Items.CHERRY_SAPLING},
            {Blocks.MANGROVE_LEAVES, Items.MANGROVE_PROPAGULE},
        };
        for (Object[] row : expected) {
            BlockState leaves = ((Block) row[0]).defaultBlockState();
            Item found = AeTreeSapling.forLeaves(helper.getLevel(), helper.absolutePos(BASE), leaves).orElse(null);
            if (found != row[1]) {
                helper.fail(Component.literal(row[0] + " should name " + row[1] + " but named " + found));
            }
        }
        helper.succeed();
    }

    private static void plantingRules(GameTestHelper helper) {
        Player player = player(helper);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.OAK_SAPLING, 2));
        helper.setBlock(BASE.below(), Blocks.STONE);
        if (AeReplanter.plantSapling(helper.getLevel(), player, helper.absolutePos(BASE), Items.OAK_SAPLING)) {
            helper.fail(Component.literal("a sapling cannot be planted on stone"));
        }
        expectCarried(helper, player, Items.OAK_SAPLING, 2);
        helper.setBlock(BASE.below(), Blocks.DIRT);
        helper.setBlock(BASE, Blocks.OAK_LOG);
        if (AeReplanter.plantSapling(helper.getLevel(), player, helper.absolutePos(BASE), Items.OAK_SAPLING)) {
            helper.fail(Component.literal("planting must not replace a surviving log"));
        }
        expectCarried(helper, player, Items.OAK_SAPLING, 2);
        helper.setBlock(BASE, Blocks.AIR);
        if (!AeReplanter.plantSapling(helper.getLevel(), player, helper.absolutePos(BASE), Items.OAK_SAPLING)) {
            helper.fail(Component.literal("a suitable base should use the offhand sapling"));
        }
        expectCarried(helper, player, Items.OAK_SAPLING, 1);
        helper.succeed();
    }

    private static AABB treeBox(GameTestHelper helper) {
        return new AABB(helper.absolutePos(BASE)).inflate(2, TRUNK + 1, 2);
    }

    private static int logDrops(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, treeBox(helper)).stream()
            .filter(drop -> drop.getItem().is(Items.OAK_LOG)).mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    /** Reproduces vanilla's post-event cut, including the tool copy made before its final wear. */
    private static void finishStruck(GameTestHelper helper, Player player, ItemStack axe, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        BlockState state = helper.getBlockState(relative);
        ItemStack destroyedWith = axe.copy();
        axe.mineBlock(helper.getLevel(), state, pos, player);
        helper.setBlock(relative, Blocks.AIR);
        state.getBlock().playerDestroy(helper.getLevel(), player, pos, state, null, destroyedWith);
    }

    /**
     * A trunk of five logs and a crown, on a block of dirt.
     *
     * <p>The crown is a ring of four leaves around each of the top two logs and a three-by-three cap over the
     * top, all with the leaf's {@code persistent} flag as asked and a distance of one, which is what a
     * generated tree's leaves next to a trunk carry.
     */
    private static void tree(GameTestHelper helper, Block log, Block leaves, boolean persistent) {
        helper.setBlock(BASE.below(), Blocks.DIRT);
        for (int y = 0; y < TRUNK; y++) {
            helper.setBlock(BASE.above(y), log);
        }
        BlockState leaf = leaves.defaultBlockState()
            .setValue(LeavesBlock.PERSISTENT, persistent)
            .setValue(LeavesBlock.DISTANCE, 1);
        for (int y = 3; y <= 4; y++) {
            helper.setBlock(BASE.offset(1, y, 0), leaf);
            helper.setBlock(BASE.offset(-1, y, 0), leaf);
            helper.setBlock(BASE.offset(0, y, 1), leaf);
            helper.setBlock(BASE.offset(0, y, -1), leaf);
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                helper.setBlock(BASE.offset(x, TRUNK, z), leaf);
            }
        }
    }

    private static void expectTrunkStanding(GameTestHelper helper, Block log) {
        for (int y = 0; y < TRUNK; y++) {
            if (!helper.getBlockState(BASE.above(y)).is(log)) {
                helper.fail(Component.literal("the log at height " + y + " should be standing, but the block is "
                    + helper.getBlockState(BASE.above(y))));
            }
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
            helper.fail(Component.literal("the player should carry " + expected + " of " + item + " but has "
                + carried));
        }
    }

    private static net.minecraft.core.Holder<Enchantment> enchantment(GameTestHelper helper,
                                                                     ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static ItemStack axe(GameTestHelper helper, int timberLevel) {
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        if (timberLevel > 0) {
            axe.enchant(enchantment(helper, AeEnchantments.TIMBER), timberLevel);
        }
        return axe;
    }

    private static Player player(GameTestHelper helper) {
        return helper.makeMockPlayer(GameType.SURVIVAL);
    }

    private static BreakBlockEvent strike(GameTestHelper helper, Player player, ItemStack axe, BlockPos relative) {
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        BlockPos absolute = helper.absolutePos(relative);
        return NeoForge.EVENT_BUS.post(new BreakBlockEvent(
            helper.getLevel(), absolute, helper.getLevel().getBlockState(absolute), player));
    }

    /** Runs the body with the fell roll held, putting back whatever was held before, not null. */
    private static void withFell(DoubleSupplier rolls, Runnable body) {
        DoubleSupplier before = AeTimberDice.heldRolls();
        AeTimberDice.hold(rolls);
        try {
            body.run();
        } finally {
            AeTimberDice.hold(before);
        }
    }

    /** As above for the backlash dice, which the gametest server holds at NEVER underneath every case. */
    private static void withBacklash(DoubleSupplier rolls, Runnable body) {
        DoubleSupplier before = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(rolls);
        try {
            body.run();
        } finally {
            AeBacklashDice.hold(before);
        }
    }
}
