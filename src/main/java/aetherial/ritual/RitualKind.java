package aetherial.ritual;

/**
 * The four things the altar can perform, and how long each takes to play out in the world.
 *
 * <p>Section 3: <b>the GUI is for the decision and the world is for the drama.</b> A commit closes the screen and
 * the operation runs over ticks at the altar, with the server deciding every step and the clients drawing it.
 * This enum is the part of that which is arithmetic rather than world, so it is game-free and unit-tested.
 *
 * <p><b>The durations are provisional</b>, and they are here and nowhere else so a tuning pass is one file. They
 * were picked so the ordinary operation is short enough to repeat without resentment and the two fallible ones
 * are long enough to be watched — a gamble that resolves before the player has turned round to look at it has not
 * been shown to them. Ambience is meant to make rituals <i>faster</i> (section 14) but whether its three jobs are
 * one number or three is still-open 15, so nothing here reads the room yet.
 *
 * <p><b>Checkpoints rather than every tick.</b> A ritual pays, re-checks the room and consumes its offerings at
 * one tick in {@link #CHECK_INTERVAL}, and on the last tick. Re-checking the room means a fresh structure scan —
 * {@code AltarScan} is thousands of block reads — and a scan every tick is the one thing that class has always
 * warned against; every half second is fast enough that a player who pulls a Brazier out sees the ritual stop.
 */
public enum RitualKind {
    /** Section 5's ordinary pull. The one players will repeat most, so the shortest. */
    EXTRACTION(60),

    /** Section 5's gamble on a borrowed level. Long enough to watch the roll land. */
    OVER_CAP_EXTRACTION(100),

    /** Section 6's purge, the other gamble, for the same reason. */
    CURSE_REMOVAL(100),

    /** Section 16's application, pulling the offerings in from the pedestals. */
    INSCRIPTION(80),

    /**
     * The enchanting page's fourth offer — the user's "quick ritual". Two seconds: long enough to be a rite and to
     * be interrupted, short enough that the table still feels like a table.
     */
    ENCHANTING(40),

    /** Restores durability after the staged essence charge, then takes the chosen pedestal materials. */
    REPAIR(60);

    /** Ticks between two checkpoints. The last tick of a ritual is always one as well. */
    public static final int CHECK_INTERVAL = 10;

    private final int durationTicks;

    RitualKind(int durationTicks) {
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("a ritual must take time, or it is a button");
        }
        this.durationTicks = durationTicks;
    }

    /** How long this ritual runs, from the commit to the result. */
    public int durationTicks() {
        return this.durationTicks;
    }

    /**
     * Whether the ritual acts on this tick: pays its next instalment, re-checks the room, consumes offerings.
     *
     * <p>The first tick is a checkpoint too, which is what makes a ritual whose room was broken between the
     * commit and the first tick stop before anything is taken at all.
     */
    public boolean isCheckpoint(long elapsed) {
        return elapsed >= 0 && (elapsed % CHECK_INTERVAL == 0 || this.isFinished(elapsed));
    }

    /** Whether the whole price is owed and the result is due. */
    public boolean isFinished(long elapsed) {
        return elapsed >= this.durationTicks;
    }

    /**
     * How far through the ritual is, from 0 to 1, for a renderer.
     *
     * <p>A {@code double} elapsed so a client can pass partial ticks and the animation does not step.
     */
    public float progress(double elapsed) {
        return (float) Math.clamp(elapsed / this.durationTicks, 0.0, 1.0);
    }
}
