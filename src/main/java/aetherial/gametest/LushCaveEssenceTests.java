package aetherial.gametest;

import java.util.function.DoubleSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import aetherial.essence.AeCaveEssence;
import aetherial.essence.CaveEssence;
import aetherial.essence.EssenceOrb;
import aetherial.registry.AeEntities;

/**
 * The lush caves' plants, in a world: which breaks pay, and that a pick pays only once the berries are gone.
 *
 * <p><b>The coin is held to pay</b> for every case here and restored to what it was afterwards; the rest of the
 * suite holds it never to pay. The air half — loose motes near a player in a lush cave — is <b>not</b> covered:
 * the gametest world is superflat with no lush-cave biome to stand in, so it is a test row, and its arithmetic is
 * unit-tested in {@code CaveEssenceTest}.
 *
 * <p><b>Breaks are posted as {@code BreakBlockEvent}s</b>, for the reason {@code UtilityPowerTests} gives at length:
 * {@code level.destroyBlock} fires none, and the only player who could break a block for real is hardcoded
 * creative.
 */
public final class LushCaveEssenceTests {
    /**
     * On the structure's own column, relative x = z = 0, because every case here looks for motes with an entity
     * query and that only sees force-loaded chunks — the gametest trap in {@code docs/API-NOTES-26.2.md}.
     */
    private static final BlockPos PLANT = new BlockPos(0, 1, 0);

    private static final DoubleSupplier ALWAYS_PAYS = () -> 0.0;

    private LushCaveEssenceTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "breaking_a_spore_blossom_can_scatter_essence", LushCaveEssenceTests::blossom);
        AeGameTest.register(event, "breaking_stone_scatters_no_cave_essence", LushCaveEssenceTests::stone);
        AeGameTest.register(event, "picked_glow_berries_pay_only_once_they_are_gone", LushCaveEssenceTests::berries);
    }

    private static void blossom(GameTestHelper helper) {
        helper.setBlock(PLANT.above(), Blocks.STONE);
        helper.setBlock(PLANT, Blocks.SPORE_BLOSSOM);
        int paid = breakPaying(helper, PLANT);
        if (paid != CaveEssence.HARVEST_POINTS) {
            helper.fail(Component.literal("breaking a spore blossom scattered " + paid + " essence rather than "
                + CaveEssence.HARVEST_POINTS));
        }
        helper.succeed();
    }

    private static void stone(GameTestHelper helper) {
        helper.setBlock(PLANT, Blocks.STONE);
        int paid = breakPaying(helper, PLANT);
        if (paid != 0) {
            helper.fail(Component.literal("breaking plain stone scattered " + paid + " cave essence"));
        }
        helper.succeed();
    }

    /**
     * Two laden vines are clicked; the berries come off only one. The picked one pays and the other does not,
     * which is the whole reason the pick is checked a tick late rather than paid on the click. Stacked on the
     * forced column, far enough apart that one's motes cannot land in the other's box.
     */
    private static void berries(GameTestHelper helper) {
        BlockPos picked = PLANT.above();
        BlockPos kept = PLANT.above(5);
        for (BlockPos vine : new BlockPos[] {picked, kept}) {
            helper.setBlock(vine.above(), Blocks.STONE);
            helper.setBlock(vine, Blocks.CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.BERRIES, true));
        }

        DoubleSupplier before = AeCaveEssence.holding();
        AeCaveEssence.hold(ALWAYS_PAYS);
        AeCaveEssence.notePick(helper.getLevel(), helper.absolutePos(picked));
        AeCaveEssence.notePick(helper.getLevel(), helper.absolutePos(kept));
        BlockState vine = helper.getBlockState(picked);
        helper.setBlock(picked, vine.setValue(BlockStateProperties.BERRIES, false));

        helper.runAfterDelay(3, () -> {
            AeCaveEssence.hold(before);
            int fromPicked = orbValue(helper, picked);
            int fromKept = orbValue(helper, kept);
            if (fromPicked != CaveEssence.HARVEST_POINTS) {
                helper.fail(Component.literal("a picked vine paid " + fromPicked + " rather than "
                    + CaveEssence.HARVEST_POINTS));
            }
            if (fromKept != 0) {
                helper.fail(Component.literal("a clicked vine that kept its berries paid " + fromKept));
            }
            helper.succeed();
        });
    }

    /** Breaks the block at this position with the coin held to pay, and counts what landed there. */
    private static int breakPaying(GameTestHelper helper, BlockPos pos) {
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        BlockPos absolute = helper.absolutePos(pos);
        DoubleSupplier before = AeCaveEssence.holding();
        AeCaveEssence.hold(ALWAYS_PAYS);
        try {
            NeoForge.EVENT_BUS.post(new BreakBlockEvent(
                helper.getLevel(), absolute, helper.getLevel().getBlockState(absolute), player));
        } finally {
            AeCaveEssence.hold(before);
        }
        return orbValue(helper, pos);
    }

    /** The essence standing in motes within a block and a half of this position. Tight, for the neighbours. */
    private static int orbValue(GameTestHelper helper, BlockPos pos) {
        return helper.getEntities(AeEntities.ESSENCE_ORB.get(), pos, 1.5).stream()
            .mapToInt(EssenceOrb::value).sum();
    }
}
