package aetherial.ritual;

import java.util.function.DoubleSupplier;

import net.minecraft.server.level.ServerLevel;

/**
 * The roll a fallible ritual is decided by, and the one place a test can hold it still.
 *
 * <p>The same seam {@code AeBacklashDice} is, built for the same reason and deliberately kept separate from it.
 * Sharing one held supplier would mean a case forcing a backlash also forced every ritual in the same world to
 * its worst outcome, and the two are wanted at opposite settings far more often than together: the gametest
 * server holds backlashes off so nothing is ambushed, and holds rituals to <i>succeed</i> so a case about
 * moving an enchantment is about moving an enchantment.
 *
 * <p><b>A {@link DoubleSupplier} rather than a {@code RandomSource}</b>, because one roll in {@code [0, 1)} is
 * the whole of what a ritual ever asks for — the argument is written out at length in {@code AeBacklashDice},
 * including the intermittent suite failure that came of every caller passing the live random instead.
 *
 * <p><b>Held for the whole gametest server rather than per test.</b> {@code AeGameTests.onRegisterTests}
 * installs {@link #NEVER_FAILS}, behind the same {@code isGameTestServer()} guard everything else there sits
 * behind. A case that wants a failure holds {@link #ALWAYS_FAILS} itself and restores <b>what was there
 * before</b> rather than null — releasing instead would hand every case after it back to the live random, which
 * is the bug this class exists to prevent. <b>Nothing installs anything in production.</b>
 */
public final class AeRitualDice {
    /**
     * Rolls so high that no ritual ever fails.
     *
     * <p>Safe whatever {@code RitualRisk.MAX_FAILURE} is ever tuned to, one included: {@link RitualRisk#fails}
     * compares strictly less-than, so a roll of 1.0 loses even against a certainty.
     */
    public static final DoubleSupplier NEVER_FAILS = () -> 1.0;

    /**
     * Rolls so low that every ritual fails.
     *
     * <p>Not the same as "every ritual is refused". The verdict still runs first, so a case that forces this
     * and gets a refusal has found a bug in the verdict rather than a failed ritual. This forces the coin,
     * never the rules.
     */
    public static final DoubleSupplier ALWAYS_FAILS = () -> 0.0;

    /** Null in production and in a dev client. Written once from the mod bus, read from the server thread. */
    private static volatile DoubleSupplier held;

    private AeRitualDice() {}

    /** The roll this level's rituals are decided by: its own random, unless something is holding it. */
    public static DoubleSupplier of(ServerLevel level) {
        DoubleSupplier fixed = held;
        return fixed != null ? fixed : level.getRandom()::nextDouble;
    }

    /** Holds every ritual roll to one value, or releases them with null. <b>Gametests only.</b> */
    public static void hold(DoubleSupplier rolls) {
        held = rolls;
    }

    /** What is being held, or null if the rolls are the level's own. For a test restoring what it replaced. */
    public static DoubleSupplier heldRolls() {
        return held;
    }
}
