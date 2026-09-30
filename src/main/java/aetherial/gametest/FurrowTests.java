package aetherial.gametest;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/**
 * Does Furrow till the square it promises, and charge for exactly the blocks it tilled?
 *
 * <p>{@code FurrowAreaTest} proves which cells a level asks for. What it cannot prove is that the handler is
 * wired to a hoe's use at all, that the clicked block still comes out tilled exactly once, that the wear is one
 * point per block, and that the re-entry guard actually stops each neighbour from starting a square of its own.
 * Each case therefore drives the seam the mod listens to — {@code ItemStack.useOn}, which posts
 * {@code UseItemOnBlockEvent} — with a real hoe over a plate of real dirt.
 *
 * <p>The plate is seven by seven and sits one block clear of the floor with air above it, because vanilla only
 * tills dirt that has air over it. It stays inside the test's padding on both axes: the widest square reaches
 * three blocks from the click, and the clicks below are all within a block of the plate's middle.
 */
public final class FurrowTests {
    /** The middle of the plate, relative to the test's corner. */
    private static final BlockPos CENTRE = new BlockPos(0, 2, 0);

    /** How far the plate reaches from its middle. Three is one more than the widest square needs. */
    private static final int REACH = 3;

    private FurrowTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "furrow_tills_three_by_three_and_wears_one_per_block",
            FurrowTests::threeByThree);
        AeGameTest.register(event, "furrow_two_by_two_leans_toward_the_crosshair", FurrowTests::twoByTwoLeans);
        AeGameTest.register(event, "furrow_four_by_four_tills_sixteen", FurrowTests::fourByFour);
        AeGameTest.register(event, "furrow_charges_only_for_blocks_it_tilled", FurrowTests::chargesForTilledOnly);
        AeGameTest.register(event, "furrow_stops_when_the_hoe_breaks_nearest_first", FurrowTests::stopsWhenBroken);
        AeGameTest.register(event, "furrow_does_nothing_without_the_enchantment", FurrowTests::unenchanted);
        AeGameTest.register(event, "furrow_sneaking_tills_one_block", FurrowTests::sneakingTillsOne);
        AeGameTest.register(event, "furrow_leaves_a_refused_click_alone", FurrowTests::refusedClick);
    }

    /** Level II. Nine blocks, nine points of wear, and the clicked block only once. */
    private static void threeByThree(GameTestHelper helper) {
        plate(helper);
        ItemStack hoe = furrowHoe(helper, 2);

        till(helper, hoe, CENTRE, 0.5, 0.5);

        expectTilled(helper, square(-1, 1, -1, 1));
        expectWear(helper, hoe, 9);
        helper.succeed();
    }

    /**
     * Level I, clicked in the north-east corner of its block: the click and the three toward that corner.
     *
     * <p>Every other quadrant is covered by {@code FurrowAreaTest}; this one proves the hit location is read
     * in the right sign, which is the part that needs a world to be wrong.
     */
    private static void twoByTwoLeans(GameTestHelper helper) {
        plate(helper);
        ItemStack hoe = furrowHoe(helper, 1);

        // x = 0.9 is the east half, z = 0.1 is the north half (negative z), so the square takes x 0..1, z -1..0.
        till(helper, hoe, CENTRE, 0.9, 0.1);

        expectTilled(helper, square(0, 1, -1, 0));
        expectWear(helper, hoe, 4);
        helper.succeed();
    }

    /** Level III. The most the enchantment ever does to one click, and the most wear it ever costs. */
    private static void fourByFour(GameTestHelper helper) {
        plate(helper);
        ItemStack hoe = furrowHoe(helper, 3);

        till(helper, hoe, CENTRE, 0.1, 0.1);

        // West and north half, so the clicked block is in the middle four of sixteen with the extra row and
        // column on the negative side.
        expectTilled(helper, square(-2, 1, -2, 1));
        expectWear(helper, hoe, 16);
        helper.succeed();
    }

    /**
     * Wear follows the blocks that were tilled, not the blocks that were asked for.
     *
     * <p>One neighbour is stone and another has a block over it, so vanilla refuses both. The user's rule is
     * one durability per block tilled; charging for a refused neighbour would be a hoe that wears out on
     * ground it never touched.
     */
    private static void chargesForTilledOnly(GameTestHelper helper) {
        plate(helper);
        helper.setBlock(CENTRE.offset(1, 0, 0), Blocks.STONE);
        helper.setBlock(CENTRE.offset(0, 1, 1), Blocks.STONE);
        ItemStack hoe = furrowHoe(helper, 2);

        till(helper, hoe, CENTRE, 0.5, 0.5);

        Set<String> expected = square(-1, 1, -1, 1);
        expected.remove(key(1, 0));
        expected.remove(key(0, 1));
        expectTilled(helper, expected);
        expectWear(helper, hoe, 7);
        helper.succeed();
    }

    /**
     * A hoe with two points left tills two blocks: the one clicked and the nearest to it.
     *
     * <p>Nearest-first is what makes the survivors the blocks the player aimed at, so the test names the second
     * block rather than only counting. From a click on the south-east half the level III square is x -1..2,
     * z -1..2, and the nearest cell after the click by distance, then x, then z is {@code (-1, 0)}.
     */
    private static void stopsWhenBroken(GameTestHelper helper) {
        plate(helper);
        ItemStack hoe = furrowHoe(helper, 3);
        hoe.setDamageValue(hoe.getMaxDamage() - 2);

        till(helper, hoe, CENTRE, 0.9, 0.9);

        Set<String> expected = new HashSet<>();
        expected.add(key(0, 0));
        expected.add(key(-1, 0));
        expectTilled(helper, expected);
        if (!hoe.isEmpty()) {
            helper.fail(Component.literal("the hoe should have broken on its last point, but " + hoe
                + " is still held"));
        }
        helper.succeed();
    }

    /** The control. A plain hoe tills the one block it was used on. */
    private static void unenchanted(GameTestHelper helper) {
        plate(helper);
        ItemStack hoe = furrowHoe(helper, 0);

        till(helper, hoe, CENTRE, 0.5, 0.5);

        expectTilled(helper, square(0, 0, 0, 0));
        expectWear(helper, hoe, 1);
        helper.succeed();
    }

    /** Sneaking is the escape hatch: a single furrow beside water, with the enchantment still on the hoe. */
    private static void sneakingTillsOne(GameTestHelper helper) {
        plate(helper);
        ItemStack hoe = furrowHoe(helper, 3);
        Player player = player(helper);
        player.setShiftKeyDown(true);

        till(helper, player, hoe, CENTRE, 0.5, 0.5);

        expectTilled(helper, square(0, 0, 0, 0));
        expectWear(helper, hoe, 1);
        helper.succeed();
    }

    /**
     * A click vanilla refuses widens nothing.
     *
     * <p>The clicked block is stone, so nothing is tilled at all — including the dirt all around it. Handling
     * the neighbours before the clicked block would have tilled a square around a block the hoe then refused.
     */
    private static void refusedClick(GameTestHelper helper) {
        plate(helper);
        helper.setBlock(CENTRE, Blocks.STONE);
        ItemStack hoe = furrowHoe(helper, 3);

        till(helper, hoe, CENTRE, 0.5, 0.5);

        expectTilled(helper, new HashSet<>());
        expectWear(helper, hoe, 0);
        helper.succeed();
    }

    /** A square of dirt with open air over it. */
    private static void plate(GameTestHelper helper) {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                helper.setBlock(CENTRE.offset(x, 0, z), Blocks.DIRT);
                helper.setBlock(CENTRE.offset(x, 1, z), Blocks.AIR);
            }
        }
    }

    private static ItemStack furrowHoe(GameTestHelper helper, int level) {
        ItemStack hoe = new ItemStack(Items.DIAMOND_HOE);
        if (level > 0) {
            hoe.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(aetherial.enchant.AeEnchantments.FURROW), level);
        }
        return hoe;
    }

    private static Player player(GameTestHelper helper) {
        return helper.makeMockPlayer(GameType.SURVIVAL);
    }

    private static void till(GameTestHelper helper, ItemStack hoe, BlockPos relative, double fractionX,
                             double fractionZ) {
        till(helper, player(helper), hoe, relative, fractionX, fractionZ);
    }

    /**
     * Uses the hoe on the top of a block, the way a right-click does.
     *
     * <p>Through {@code ItemStack.useOn} rather than the item's, because that is what posts the event Furrow
     * listens to and what a real click reaches. The hit location's fractions are where the crosshair was on the
     * block's top face.
     */
    private static void till(GameTestHelper helper, Player player, ItemStack hoe, BlockPos relative,
                             double fractionX, double fractionZ) {
        BlockPos absolute = helper.absolutePos(relative);
        player.setItemInHand(InteractionHand.MAIN_HAND, hoe);
        BlockHitResult hit = new BlockHitResult(
            new Vec3(absolute.getX() + fractionX, absolute.getY() + 1.0, absolute.getZ() + fractionZ),
            Direction.UP, absolute, false);
        hoe.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, hoe, hit));
    }

    private static String key(int x, int z) {
        return x + "," + z;
    }

    private static Set<String> square(int fromX, int toX, int fromZ, int toZ) {
        Set<String> cells = new HashSet<>();
        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                cells.add(key(x, z));
            }
        }
        return cells;
    }

    /** Fails naming the cells that differ, so a wrong square says which way it was wrong. */
    private static void expectTilled(GameTestHelper helper, Set<String> expected) {
        Set<String> tilled = new HashSet<>();
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                if (helper.getBlockState(CENTRE.offset(x, 0, z)).is(Blocks.FARMLAND)) {
                    tilled.add(key(x, z));
                }
            }
        }
        if (!tilled.equals(expected)) {
            Set<String> missing = new HashSet<>(expected);
            missing.removeAll(tilled);
            Set<String> extra = new HashSet<>(tilled);
            extra.removeAll(expected);
            helper.fail(Component.literal("tilled the wrong cells: missing " + missing + ", extra " + extra));
        }
    }

    private static void expectWear(GameTestHelper helper, ItemStack hoe, int expected) {
        if (hoe.getDamageValue() != expected) {
            helper.fail(Component.literal("the hoe took " + hoe.getDamageValue() + " wear, expected " + expected));
        }
    }
}
