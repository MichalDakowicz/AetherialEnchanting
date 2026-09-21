package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.essence.EssenceOrb;

/**
 * Does a scatter add up to what was scattered?
 *
 * <p>{@link EssenceOrb#award} splits a drop into several motes so that a big loss looks like one, and a split
 * loop is exactly the shape of code that loses or duplicates a remainder. The failure is silent in play — a
 * player collects a scatter and is simply short, with nothing to compare against — so it is worth a test even
 * though the loop is five lines.
 *
 * <p><b>Collecting is deliberately not tested here, and the reason is the 26.2 trap already written up in
 * {@code docs/API-NOTES-26.2.md}.</b> {@code EssenceOrb.playerTouch} banks through {@code AeEssence.gain},
 * which takes a {@code ServerPlayer} so a client-side write cannot compile — and the only server player a
 * gametest can make has a null {@code connection}, so writing the synced essence attachment on it throws
 * inside NeoForge's own sync path. Pickup, the death scatter and the respawn rules therefore go back to the
 * user as test rows.
 */
public final class EssenceOrbTests {
    /** Big enough to force several motes at any sane cap, and not a multiple of one. */
    private static final int SCATTERED = 100;

    /** Wide enough to catch the whole scatter and narrow enough to miss the next test's. */
    private static final double SEARCH_RADIUS = 6.0;

    private EssenceOrbTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "essence_scatter_adds_up", EssenceOrbTests::scatterAddsUp);
        AeGameTest.register(event, "essence_scatter_of_nothing_makes_nothing", EssenceOrbTests::nothingMakesNothing);
    }

    /**
     * The motes together are worth exactly what was scattered, and none of them is worth nothing.
     *
     * <p>Both halves matter. A total that is short means the remainder was dropped; a mote worth zero is one a
     * player can never collect and which sits there until it despawns, looking like a bug in the pickup code.
     */
    private static void scatterAddsUp(GameTestHelper helper) {
        Vec3 where = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        EssenceOrb.award(helper.getLevel(), where, SCATTERED);

        List<EssenceOrb> motes = motesNear(helper, where);
        if (motes.isEmpty()) {
            helper.fail(Component.literal("scattering " + SCATTERED + " produced no motes at all"));
        }

        int total = 0;
        for (EssenceOrb mote : motes) {
            if (mote.value() <= 0) {
                helper.fail(Component.literal("a mote worth " + mote.value() + " was scattered"));
            }
            total += mote.value();
        }

        if (total != SCATTERED) {
            helper.fail(Component.literal("scattered " + SCATTERED + " and the motes add up to " + total
                + " across " + motes.size() + " of them"));
        }
        helper.succeed();
    }

    /** Nothing scatters nothing. A mote worth zero would be litter that cannot be picked up. */
    private static void nothingMakesNothing(GameTestHelper helper) {
        Vec3 where = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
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
