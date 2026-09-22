package aetherial.ritual;

/**
 * How likely a fallible ritual is to fail, and what a room can do about it.
 *
 * <p>Section 5 makes pulling an over-cap level <b>an expensive ritual with a real failure chance</b> rather than
 * a routine operation, and section 6 says curse removal follows the same pattern. Two operations with one curve
 * is deliberate: a player who has learned what the odds on one look like should not have to learn a second
 * shape, and two independently tuned curves would drift the moment either was touched.
 *
 * <h2>The shape, and why it is this one</h2>
 *
 * <p><b>A floor plus a linear slope, capped below certainty</b> — the same shape {@code BacklashChance} uses,
 * and chosen for the same reason. Compounding (<code>1 - (1 - p)^d</code>) is the more natural probability and
 * approaches certainty asymptotically, which means it never reaches a number a player can be told; a linear
 * slope with a cap always does. The floor exists because a ritual that was risk-free at depth one would make
 * the first over-cap level a routine operation, which is precisely what section 5 says this is not.
 *
 * <h2>{@link #MIN_FAILURE} is a rule, not a tuning number</h2>
 *
 * <p>It is the one constant here that a balance pass may not set to zero. Section 5's whole argument is that
 * over-cap extraction is <i>a gamble the player can afford to lose, so they will actually take it</i> — and a
 * gamble with no losing side is a purchase. A room decorated far enough to drive the chance to nothing would
 * delete the section rather than tune it, so the relief below approaches this floor and never crosses it. This
 * is the same standing {@code BacklashChance.MAX_CHANCE} has, and it is worth saying which way each one points:
 * that one forbids certain failure of a <i>use</i>, this one forbids certain success of a <i>ritual</i>.
 *
 * <p>Note that it is <b>not</b> the mirror of {@code MIN_GROUNDING_FACTOR}, which was written as a rule of the
 * same kind and was then overturned by the user — Grounding at its ceiling cancels backlash outright. The
 * difference is where the argument comes from: that one was an invariant this file's author inferred, and this
 * one is a sentence section 5 actually contains. If the user wants a perfectly safe ritual, this constant is
 * where that decision lands and the section has to change with it.
 *
 * <h2>Ambience is what a room spends on the odds</h2>
 *
 * <p>Section 14 gives the free tier — the {@code AMBIENCE} role, on the {@code PROCESS} curve — three jobs:
 * rituals are <i>faster, cheaper and better</i>. <b>This is "better", and it is the first consumer that
 * contribution has ever had.</b> It is the right one of the three to build first because it is the only one
 * that needs no ritual staging to be felt: speed needs section 3's ticks, cost needs a second opinion about
 * every price in the mod, and odds are one multiplication.
 *
 * <p><b>Multiplicative, not subtractive</b>, and that is forced rather than tidy — the same argument Grounding's
 * term in {@code BacklashChance} lost and won on. A flat subtraction at or above the floor term would take a
 * shallow ritual to exactly zero, and it would do it at a *different* amount of ambience depending on the depth,
 * so the one room that made a depth-one pull free would still be a coin flip on a depth-three one. A factor
 * scales with what it is reducing, which is the behaviour a player can reason about from one observation.
 *
 * <p><b>The numbers here are provisional and this is their only home</b>, per the rule
 * {@code BacklashChance}, {@code NativePowers} and {@code ExtractionCost} are all under: nothing is spelled out
 * at a call site, so a tuning pass is an edit to this file alone.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule.
 */
public final class RitualRisk {
    /**
     * The chance a ritual fails before depth is counted.
     *
     * <p>A floor rather than a slope alone: the first level past the cap is still borrowed power, and a ritual
     * that could not fail at depth one would be an ordinary extraction wearing a longer name.
     */
    public static final double BASE_FAILURE = 0.12;

    /** What each level past the vanilla cap adds. Linear, for the reason the class javadoc gives. */
    public static final double FAILURE_PER_DEPTH = 0.09;

    /**
     * The ceiling on failure, before ambience is counted.
     *
     * <p>A tuning number rather than a rule, unlike {@link #MIN_FAILURE}. Nothing in section 5 requires a
     * ceiling; it is here because a ritual whose odds a player reads as "probably not" is one nobody ever
     * performs, and a feature nobody performs is indistinguishable from one that was never built.
     */
    public static final double MAX_FAILURE = 0.55;

    /** The floor on failure. <b>A rule, not a tuning number</b> — see the class javadoc. */
    public static final double MIN_FAILURE = 0.05;

    /**
     * What one whole step of ambience takes off the chance, as a fraction of it.
     *
     * <p>Whole steps rather than the raw count, so this reads on the same curve as a Brazier's reach and an
     * Unbinding Stone's batch — a player who has learned that four of something is worth two steps has learned
     * it for every role at once.
     */
    public static final double AMBIENCE_RELIEF_PER_STEP = 0.15;

    private RitualRisk() {}

    /**
     * How likely this ritual is to fail.
     *
     * @param depth          how far past its vanilla cap the level being moved sits. One or more; a depth of
     *                       zero is not a ritual, and is clamped rather than rejected because the caller that
     *                       could pass one has already been refused by the verdict.
     * @param ambienceSteps  whole steps of the {@code AMBIENCE} role, from {@code RoomSurvey.steps}.
     */
    public static double failureChance(int depth, int ambienceSteps) {
        double raw = BASE_FAILURE + FAILURE_PER_DEPTH * Math.max(1, depth);
        double capped = Math.min(MAX_FAILURE, raw);
        double relieved = capped * Math.max(0.0, 1.0 - AMBIENCE_RELIEF_PER_STEP * Math.max(0, ambienceSteps));
        return Math.max(MIN_FAILURE, Math.min(MAX_FAILURE, relieved));
    }

    /**
     * Whether a roll in {@code [0, 1)} loses against a chance.
     *
     * <p><b>Strictly less-than</b>, which is what makes a roll of exactly 1.0 lose against every chance this
     * class can produce — including one somebody later tunes to certainty. {@code AeRitualDice.NEVER_FAILS}
     * relies on that rather than on {@link #MAX_FAILURE} staying below one, because a "never" that quietly
     * started failing would put an intermittent gametest back in a form nobody would look for twice.
     */
    public static boolean fails(double chance, double roll) {
        return roll < chance;
    }

    /**
     * The chance of <i>succeeding</i>, as a whole percentage, for a surface to state.
     *
     * <p>Success rather than failure is the number shown, because every other figure on the altar's panel is
     * something the player gets for their money. <b>Rounded rather than truncated</b>, and that matters at the
     * edges: a 94.6% chance shown as 94 is a lie a player can catch, and one shown as 95 is the number they
     * would compute themselves.
     */
    public static int successPercent(double failureChance) {
        return (int) Math.round((1.0 - failureChance) * 100.0);
    }
}
