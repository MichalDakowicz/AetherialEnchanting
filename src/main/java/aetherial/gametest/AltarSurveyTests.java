package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.AltarBlockEntity;
import aetherial.menu.AltarMenu;
import aetherial.registry.AeBlocks;
import aetherial.structure.ComponentRole;
import aetherial.structure.AltarScan;
import aetherial.structure.RoomSurvey;

/**
 * Does the altar actually see its room, and does it stop rescanning once it has?
 *
 * <p>Two questions, and neither can be asked without a world. {@code AltarScan} reads block states through a
 * tag lookup and walks a line for every component it finds; until now it had **no test of any kind**, because
 * everything under it — the curve, the obstruction walk, the survey's arithmetic — is game-free and tested
 * there, and the scan itself is the one piece that is nothing but world access. The cache is the other half:
 * {@code SurveyCacheTest} proves the rule, and this proves the block entity is actually using it.
 *
 * <h2>Everything here is measured as a difference</h2>
 *
 * <p>The scan's radius is 8 and the gametest runner lays structures out in a row, so an altar in this test can
 * and does see blocks belonging to other tests. <b>No assertion below is on an absolute count.</b> Each case
 * surveys, changes exactly one thing, surveys again, and asserts the difference — which is true whatever else
 * happens to be standing nearby, and stays true if a test is ever added beside it.
 */
public final class AltarSurveyTests {
    /**
     * Where the altar goes, relative to the test's own corner.
     *
     * <p>One above the floor of an empty structure, with the components placed beside it. Nothing here needs a
     * build; the scan does not care what a component is standing on.
     */
    private static final BlockPos ALTAR = new BlockPos(0, 1, 0);

    private AltarSurveyTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "altar_survey_counts_a_component_placed_in_range",
            AltarSurveyTests::countsAComponentInRange);
        AeGameTest.register(event, "altar_survey_is_cached_between_asks",
            AltarSurveyTests::isCachedBetweenAsks);
        AeGameTest.register(event, "altar_survey_rescans_after_invalidate",
            AltarSurveyTests::rescansAfterInvalidate);
        AeGameTest.register(event, "altar_survey_for_opening_is_never_cached",
            AltarSurveyTests::openingIsNeverCached);
        AeGameTest.register(event, "structure_tethers_dim_power_but_not_shelf_capacity",
            AltarSurveyTests::tetherBrightness);
    }

    /**
     * The scan works at all: a Warding Obelisk placed in range is counted.
     *
     * <p>The obelisk rather than a Brazier or a Pedestal because it is the role nothing else in this file
     * places, so the delta is easy to reason about even before the difference-only rule above saves it.
     */
    private static void countsAComponentInRange(GameTestHelper helper) {
        AltarBlockEntity altar = placeAltar(helper);

        int before = obelisks(helper, altar);

        helper.setBlock(new BlockPos(2, 1, 0), AeBlocks.WARDING_OBELISK.get());
        altar.invalidateSurvey();

        int after = obelisks(helper, altar);
        if (after - before != 1) {
            helper.fail(Component.literal(
                "placing one warding obelisk moved the count by " + (after - before) + " rather than by 1"));
        }
        helper.succeed();
    }

    /**
     * The cache is real: a component placed and <i>not</i> announced is not seen.
     *
     * <p>This is the case that proves the block entity asks {@code SurveyCache} rather than scanning on every
     * call. It is deliberately the inverse of what a player wants — the room is stale — and that is the whole
     * point: without a cache there is nothing to keep a survey from being a scan, and a scan per ask is the
     * cost {@code AltarScan}'s javadoc has warned about since it was written.
     *
     * <p>It relies on both asks landing inside one {@code MAX_AGE_TICKS} window, which holds because a gametest
     * body runs inside a single tick — the two asks are the same game time, not merely a close one.
     */
    private static void isCachedBetweenAsks(GameTestHelper helper) {
        AltarBlockEntity altar = placeAltar(helper);

        int before = obelisks(helper, altar);

        helper.setBlock(new BlockPos(2, 1, 0), AeBlocks.WARDING_OBELISK.get());

        int after = obelisks(helper, altar);
        if (after != before) {
            helper.fail(Component.literal(
                "the survey changed from " + before + " to " + after + " without being invalidated, "
                    + "so the block entity is rescanning on every ask"));
        }
        helper.succeed();
    }

    /**
     * And the signal works: the same stale survey is corrected the moment somebody says the room changed.
     *
     * <p>Removing rather than placing, so this is not the first case over again with an extra line. A cache
     * that only ever noticed additions would pass that one and fail a player who dismantled their room.
     */
    private static void rescansAfterInvalidate(GameTestHelper helper) {
        AltarBlockEntity altar = placeAltar(helper);

        helper.setBlock(new BlockPos(2, 1, 0), AeBlocks.WARDING_OBELISK.get());
        altar.invalidateSurvey();
        int withObelisk = obelisks(helper, altar);

        helper.setBlock(new BlockPos(2, 1, 0), Blocks.AIR);
        altar.invalidateSurvey();
        int without = obelisks(helper, altar);

        if (withObelisk - without != 1) {
            helper.fail(Component.literal(
                "removing the obelisk moved the count by " + (withObelisk - without) + " rather than by 1"));
        }
        helper.succeed();
    }

    /**
     * Opening the panel always rescans, whatever the cache holds.
     *
     * <p>The sequence a player actually performs: open the altar, notice something is missing, place it, open
     * the altar again — all of it well inside one cache window. This is the one ask that must never be served
     * stale, because the answer is being compared against a block the player is standing next to.
     *
     * <p>Note that no {@code invalidateSurvey} is called here. That is the test: the second reading is expected
     * to differ from the first purely because opening is what it is.
     *
     * <p>Goes through {@code createMenu} rather than through the survey directly, because that is the path an
     * open actually takes — the menu the player is handed is what has to be fresh, not some method beside it.
     */
    private static void openingIsNeverCached(GameTestHelper helper) {
        AltarBlockEntity altar = placeAltar(helper);

        // Warm the cache through the ordinary path first, so a stale answer is available to be served.
        int before = openedRoom(helper, altar).count(ComponentRole.WARDING_OBELISK);

        helper.setBlock(new BlockPos(2, 1, 0), AeBlocks.WARDING_OBELISK.get());

        int after = openedRoom(helper, altar).count(ComponentRole.WARDING_OBELISK);
        if (after - before != 1) {
            helper.fail(Component.literal(
                "opening the altar after placing an obelisk moved the count by " + (after - before)
                    + " rather than by 1, so the panel would have shown a stale room"));
        }
        helper.succeed();
    }

    /** The world feedback must agree with the survey's obstruction rule, including its storage exception. */
    private static void tetherBrightness(GameTestHelper helper) {
        BlockPos altar = new BlockPos(5, 1, 5);
        BlockPos brazier = altar.offset(3, 0, 0);
        BlockPos shelf = altar.offset(0, 0, 3);
        helper.setBlock(altar, AeBlocks.ALTAR.get());
        helper.setBlock(brazier, AeBlocks.BRAZIER.get());
        helper.setBlock(shelf, AeBlocks.SHELF.get());
        helper.setBlock(altar.offset(1, 0, 0), Blocks.STONE);
        helper.setBlock(altar.offset(0, 0, 1), Blocks.STONE);

        var located = AltarScan.locatedComponents(helper.getLevel(), helper.absolutePos(altar));
        double brazierWeight = located.stream()
            .filter(component -> component.position().equals(helper.absolutePos(brazier))
                && component.role() == ComponentRole.BRAZIER)
            .findFirst().orElseThrow().clearness();
        double shelfWeight = located.stream()
            .filter(component -> component.position().equals(helper.absolutePos(shelf))
                && component.role() == ComponentRole.SHELF)
            .findFirst().orElseThrow().clearness();
        if (!(brazierWeight < 1.0 && brazierWeight > 0.0) || shelfWeight != 1.0) {
            helper.fail(Component.literal("tethers misread wall dimming: brazier "
                + brazierWeight + ", shelf " + shelfWeight));
        }
        helper.succeed();
    }

    /** The room as the menu a player would be handed sees it. */
    private static RoomSurvey openedRoom(GameTestHelper helper, AltarBlockEntity altar) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        if (altar.createMenu(1, player.getInventory(), player) instanceof AltarMenu menu) {
            return menu.room();
        }
        helper.fail(Component.literal("the altar built no menu at all"));
        return RoomSurvey.empty();
    }

    /** Places the altar and hands back its block entity, failing loudly if the block did not make one. */
    private static AltarBlockEntity placeAltar(GameTestHelper helper) {
        helper.setBlock(ALTAR, AeBlocks.ALTAR.get());
        return helper.getBlockEntity(ALTAR, AltarBlockEntity.class);
    }

    private static int obelisks(GameTestHelper helper, AltarBlockEntity altar) {
        return altar.survey(helper.getLevel()).count(ComponentRole.WARDING_OBELISK);
    }
}
