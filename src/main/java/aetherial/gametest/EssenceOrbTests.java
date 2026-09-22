package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.essence.EssenceOrb;
import aetherial.essence.EssenceScatter;

/**
 * Do the motes a scatter is divided into actually reach the world?
 *
 * <p><b>Only that.</b> Whether they add up is {@code EssenceScatterTest}'s question now, and the move is a bug
 * fix rather than tidying — see below. What is left here is the half no unit test can reach: {@code award}
 * builds entities and hands them to the level, and an entity that is never added is a scatter a player never
 * sees however perfect the arithmetic behind it.
 *
 * <p><b>Collecting is deliberately not tested here, and the reason is the 26.2 trap already written up in
 * {@code docs/API-NOTES-26.2.md}.</b> {@code EssenceOrb.playerTouch} banks through {@code AeEssence.gain},
 * which takes a {@code ServerPlayer} so a client-side write cannot compile — and the only server player a
 * gametest can make has a null {@code connection}, so writing the synced essence attachment on it throws
 * inside NeoForge's own sync path. Pickup, the death scatter and the respawn rules therefore go back to the
 * user as test rows.
 *
 * <h2>Why the scatter happens on the structure block and nowhere else</h2>
 *
 * <p>This test used to scatter at relative {@code (1, 2, 1)} — a block of padding away from the structure — and
 * failed about one run in several with <i>scattering 100 produced no motes at all</i>, on commits that touched
 * nothing to do with essence. The motes were always created; the <i>query</i> could not see them.
 *
 * <p>Three 26.2 facts meet here, and all three are in {@code docs/API-NOTES-26.2.md}. An entity query by box
 * walks {@code EntitySectionStorage.forEachAccessibleNonEmptySection}, which skips any section whose chunk is
 * not {@code Visibility}-accessible, and a section is stamped with its chunk's visibility <b>when it is
 * created</b> — so an entity added into a chunk that has not been promoted is added successfully and is
 * invisible to the very next query in the same tick. {@code TestInstanceBlockEntity.forceLoadChunks} forces
 * only the chunks of the <i>structure</i> bounding box, not of the padded test box, and
 * {@code GameTestInfo.tick} waits for entities to be loaded and ticking in exactly those same chunks and no
 * others. And {@code GameTestServer.startTests} picks the whole test universe's origin at random —
 * {@code random.nextIntBetweenInclusive(-14999992, 14999992)} on both axes — every single run.
 *
 * <p>So the corner's offset within its chunk is random per run, structures march across the grid 14 blocks
 * apart in x and about 15 in z, and neither is a multiple of sixteen. A relative {@code (1, 2, 1)} therefore
 * lands in the <i>neighbouring</i> chunk on some runs and some grid positions — a chunk nothing forced and
 * nothing waited for, in freshly generated terrain, racing dozens of other structures to be promoted. When it
 * lost, the query came back empty. Adding a test anywhere in the suite shifts every later test's grid slot,
 * which is how a mixin on {@code EnchantCommand} could make an essence test fail.
 *
 * <p><b>Relative {@code (0, 1, 0)} is in the structure's own chunk by construction</b>, whatever the origin:
 * it is the structure column, and a chunk is addressed by x and z alone. That is the one chunk the framework
 * both force-loads and refuses to start the test without. The fix is geometric, so it cannot go stale the way
 * a longer timeout or a retry would.
 *
 * <p><b>This is not the failure {@code AeBacklashDice} fixed</b>, though it wears the same clothes. No roll of
 * this mod's is involved: {@code award}'s only randomness is the shove it gives each mote, which happens after
 * the values are decided and cannot move anything before the query in the same tick. The dice that were loose
 * here were the game's own.
 */
public final class EssenceOrbTests {
    /** Big enough to force several motes at any sane cap, and not a multiple of one. */
    private static final int SCATTERED = 100;

    /**
     * The structure's own column, one block up.
     *
     * <p>Relative {@code (0, y, 0)} rather than anything in the padding, and the class javadoc has the whole
     * of why: it is the only position guaranteed to sit in a chunk the gametest framework has force-loaded and
     * waited for. One block up so the motes are in air rather than inside the structure block itself.
     */
    private static final BlockPos SCATTER_AT = new BlockPos(0, 1, 0);

    /** Wide enough to catch the whole scatter and narrow enough to miss the next test's. */
    private static final double SEARCH_RADIUS = 6.0;

    private EssenceOrbTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "essence_scatter_adds_up", EssenceOrbTests::scatterReachesTheWorld);
        AeGameTest.register(event, "essence_scatter_of_nothing_makes_nothing", EssenceOrbTests::nothingMakesNothing);
    }

    /**
     * Every mote the split asked for is really in the level, and worth what it was given.
     *
     * <p>The count is taken from {@link EssenceScatter#moteCount} rather than written out, so this asserts that
     * {@code award} added <i>all</i> of them — a loop that dropped its last entity would still put motes in the
     * world and would still have them add up to less than nothing anyone was counting. The total is checked too,
     * cheaply, but it is {@code EssenceScatterTest} that owns that property now.
     */
    private static void scatterReachesTheWorld(GameTestHelper helper) {
        Vec3 where = Vec3.atCenterOf(helper.absolutePos(SCATTER_AT));
        EssenceOrb.award(helper.getLevel(), where, SCATTERED);

        List<EssenceOrb> motes = motesNear(helper, where);
        int expected = EssenceScatter.moteCount(SCATTERED);
        if (motes.size() != expected) {
            helper.fail(Component.literal("scattering " + SCATTERED + " should have put " + expected
                + " motes in the world and put " + motes.size()));
        }

        int total = 0;
        for (EssenceOrb mote : motes) {
            if (mote.value() <= 0) {
                helper.fail(Component.literal("a mote worth " + mote.value() + " was scattered"));
            }
            total += mote.value();
        }
        if (total != SCATTERED) {
            helper.fail(Component.literal("scattered " + SCATTERED + " and the motes in the world are worth "
                + total));
        }
        helper.succeed();
    }

    /** Nothing scatters nothing. A mote worth zero would be litter that cannot be picked up. */
    private static void nothingMakesNothing(GameTestHelper helper) {
        Vec3 where = Vec3.atCenterOf(helper.absolutePos(SCATTER_AT));
        EssenceOrb.award(helper.getLevel(), where, 0);

        List<EssenceOrb> motes = motesNear(helper, where);
        if (!motes.isEmpty()) {
            helper.fail(Component.literal("scattering nothing produced " + motes.size() + " motes"));
        }
        helper.succeed();
    }

    /**
     * Every mote near this position.
     *
     * <p>Searched by a box around the scatter rather than across the level, because the gametest runner lays
     * structures close together and a level-wide search would count the neighbouring test's motes. That exact
     * mistake has already been made twice in this suite — see {@code UtilityPowerTests} — so it is worth
     * stating rather than repeating.
     */
    private static List<EssenceOrb> motesNear(GameTestHelper helper, Vec3 where) {
        return helper.getLevel().getEntitiesOfClass(EssenceOrb.class,
            AABB.ofSize(where, SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS));
    }
}
