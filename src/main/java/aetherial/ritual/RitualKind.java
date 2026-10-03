package aetherial.ritual;

/**
 * The operations the altar can perform. Timing belongs to the selected enchantment's {@link RitualTiming}.
 *
 * <p>Section 3: <b>the GUI is for the decision and the world is for the drama.</b> A commit closes the screen and
 * the operation runs over ticks at the altar, with the server deciding every step and the clients drawing it.
 * This enum is the part of that which is arithmetic rather than world, so it is game-free and unit-tested.
 *
 * <p><b>Checkpoints rather than every tick.</b> A ritual pays, re-checks the room and consumes its offerings at
 * one tick in {@link #CHECK_INTERVAL}, and on the last tick. Re-checking the room means a fresh structure scan —
 * {@code AltarScan} is thousands of block reads — and a scan every tick is the one thing that class has always
 * warned against; every half second is fast enough that a player who pulls a Brazier out sees the ritual stop.
 */
public enum RitualKind {
    /** Section 5's ordinary pull. The one players will repeat most, so the shortest. */
    EXTRACTION,

    /** Section 5's gamble on a borrowed level. Long enough to watch the roll land. */
    OVER_CAP_EXTRACTION,

    /** Section 6's purge, the other gamble, for the same reason. */
    CURSE_REMOVAL,

    /** Section 16's application, pulling the offerings in from the pedestals. */
    INSCRIPTION,

    /**
     * The enchanting page's fourth offer. Its actual chosen powers now decide how long it takes.
     */
    ENCHANTING,

    /** Restores durability after the staged essence charge, then takes the chosen pedestal materials. */
    REPAIR;

    /** Ticks between two checkpoints. The last tick of a ritual is always one as well. */
    public static final int CHECK_INTERVAL = 10;

}
