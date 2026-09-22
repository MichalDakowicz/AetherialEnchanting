package aetherial.essence;

/**
 * How a drop of essence is divided into motes. <b>The one home for the split.</b>
 *
 * <p>Game-free, per the workspace rule, and that is a correction rather than a preference. This arithmetic used
 * to live inside {@link EssenceOrb#award} — the only piece of essence arithmetic in the mod that was not in a
 * class of its own, while {@link Essence}, {@link EssenceGain} and {@link EssenceLevels} all were. The cost of
 * the exception was real: the only thing guarding <i>the motes add up to what was scattered</i> was a gametest
 * that scattered into a live world and counted what came back, and counting entities in a world turned out to
 * be a far less reliable measurement than the five lines it was measuring. The whole of that story is in
 * {@code EssenceOrbTests}. The property is arithmetic, so it belongs where arithmetic can be asserted.
 */
public final class EssenceScatter {
    /**
     * The largest a single mote may be worth.
     *
     * <p>A cap rather than a fixed size, so that a big death scatters several motes and reads as a big loss.
     * Without it a hundred points would be one mote and a player would see no difference between losing a
     * little and losing a lot — and the size of a scatter is the only feedback essence gives about how much
     * was just gained or lost.
     *
     * <p>It is also what keeps motes few by construction, which {@link EssenceOrb} needs: motes deliberately
     * do not merge, so nothing downstream will thin out a scatter that was made too fine.
     */
    public static final int MAX_PER_ORB = 24;

    private EssenceScatter() {}

    /**
     * How many motes {@code points} of essence scatters into.
     *
     * <p>Exposed beside {@link #split} rather than hidden inside it so that the count can be asserted for an
     * absurd input without asking for the array that would go with it — {@code Integer.MAX_VALUE} is eighty-nine
     * million motes, which is a number worth checking and an array worth never allocating. <b>Nothing clamps
     * that here on purpose.</b> A scatter that large is upstream's mistake, and a silent cap in this class
     * would turn losing essence into a rounding error that no caller could see; the old loop would have made
     * the same eighty-nine million entities one at a time.
     *
     * @param points zero or fewer scatters nothing at all, which is what makes the empty case a real answer
     *               rather than a guard — a kill worth nothing is not a source.
     */
    public static int moteCount(int points) {
        if (points <= 0) {
            return 0;
        }
        // Written as quotient-plus-remainder rather than the usual (points + MAX - 1) / MAX, because that
        // rounding idiom overflows to a negative count at the top of the int range and would report that the
        // largest possible scatter produces no motes -- which is the exact failure this class exists to make
        // impossible to reach silently.
        return points / MAX_PER_ORB + (points % MAX_PER_ORB == 0 ? 0 : 1);
    }

    /**
     * Divides {@code points} into the motes it scatters as, largest first.
     *
     * <p>Every mote is worth at least one and at most {@link #MAX_PER_ORB}, and they sum to exactly what was
     * handed in. <b>All three halves matter.</b> A sum that is short means the remainder was dropped and the
     * player is quietly poorer; a mote worth nothing is one that can never be collected and sits in the world
     * until it despawns, looking like a bug in the pickup code; and a mote over the cap defeats the feedback
     * the cap exists for.
     */
    public static int[] split(int points) {
        int[] motes = new int[moteCount(points)];
        int remaining = points;
        for (int i = 0; i < motes.length; i++) {
            motes[i] = Math.min(remaining, MAX_PER_ORB);
            remaining -= motes[i];
        }
        return motes;
    }
}
