package aetherial.curse;

import aetherial.ritual.RitualRisk;

/**
 * What a forced curse removal costs, how often it fails, and how often a failure is permanent.
 *
 * <p>Section 6's ritual is <b>the instability system pointed backwards</b>: everywhere else the mod is about
 * power that resists being held, and here it is a curse that resists being taken. The shape it borrows is
 * section 5's, and that is deliberate rather than lazy — section 6 says in as many words that <i>failure
 * follows the pattern established for over-cap extraction</i>, so a player who has learned what one fallible
 * ritual feels like has learned both.
 *
 * <h2>It does not spend integrity, and that is settled by something already built rather than chosen</h2>
 *
 * <p>Still-open 6 asks whether resisting costs integrity. It cannot. The invariant
 * {@code AeIntegrityGrant} enforces is that <b>an item that can backlash has a pool and an item that cannot
 * does not</b> — so an ordinary cursed sword, which is what nearly every cursed item in a world is, carries no
 * pool at all. A ritual priced in integrity would therefore be one that could not be performed on the items it
 * exists for, and the failure would be silent: the altar would simply refuse, and nothing would explain why a
 * plain cursed helmet is harder to purge than a Sharpness VIII one.
 *
 * <p>So the price is essence and experience like every other ritual, and the resistance is expressed in the
 * two things that make this one frightening: <b>it fails, and a failure can be permanent</b>.
 *
 * <h2>The lock is conditional on the failure, not independent of it</h2>
 *
 * <p>Section 6 names two bad outcomes and does not say how they relate. They are built as one: <b>the ritual
 * rolls to fail, and only a failure rolls to lock.</b> Three reasons, in the order they mattered.
 *
 * <ul>
 *   <li>It is the only arrangement in which the lock <i>means</i> something in the fiction. The curse resisted,
 *       and this time the resistance held for good. An independent lock would be a curse that stuck fast on a
 *       ritual that also succeeded, which is two outcomes at once and describes nothing.
 *   <li>It makes "a very small chance" true by construction. The unconditional odds are the product of two
 *       fractions, so the number a player is shown stays small however either half is retuned — and the
 *       section's own word for it is <i>tiny</i>.
 *   <li>It gives the Warding Obelisk both of its section 14 jobs at once — <i>purge odds, and cuts the
 *       permanent-lock chance</i> — without the two arguing. Building the room helps twice over, which is what
 *       a component that gates the harshest outcome in the mod ought to do.
 * </ul>
 *
 * <p><b>The numbers here are provisional and this is their only home</b> (still-open 6 and 7), per the rule
 * {@code BacklashChance}, {@code ExtractionCost} and {@code RitualRisk} are all under.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule.
 */
public final class CurseRemoval {
    /**
     * What a purge costs in essence, before the Obelisk is counted.
     *
     * <p>Flat rather than scaled by level, and that is the one place this ritual's arithmetic departs from
     * section 5's. Every vanilla curse is a single level, so a slope would be a term that is always multiplied
     * by one — a knob that looks like it does something and does not, which is worse than no knob.
     */
    public static final int ESSENCE = 60;

    /** What it costs in experience <b>points</b>, not levels — the unit {@code ExperiencePoints} argues for. */
    public static final int EXPERIENCE = 320;

    /** How often a purge fails in a room with the bare minimum: one Warding Obelisk and nothing more. */
    public static final double BASE_FAILURE = 0.35;

    /** What one whole step of Warding Obelisk takes off that, as a fraction of it. */
    public static final double OBELISK_RELIEF_PER_STEP = 0.20;

    /**
     * The floor on failure. <b>A rule, not a tuning number</b>, and the same one
     * {@link RitualRisk#MIN_FAILURE} is: a purge that a big enough room made certain would turn the harshest
     * thing in the mod into a chore with a known price, which is exactly what section 6 says a curse must not
     * become.
     */
    public static final double MIN_FAILURE = 0.08;

    /**
     * How often a <b>failed</b> purge locks the curse on for good, in a room with one Obelisk.
     *
     * <p>Read against {@link #BASE_FAILURE} rather than on its own: the unconditional chance in the worst room
     * is the product of the two, which is where the section's <i>very small</i> comes from.
     */
    public static final double BASE_LOCK = 0.12;

    /** What one whole step of Warding Obelisk takes off the lock — section 14's second job for that block. */
    public static final double OBELISK_LOCK_RELIEF_PER_STEP = 0.30;

    /**
     * The floor on the lock chance, and <b>this one is a tuning number rather than a rule</b>.
     *
     * <p>Unlike the two above it, nothing in section 6 requires the lock to remain possible in every room. It
     * is non-zero because a room that made it impossible would let a player farm cursed gear with no tension at
     * all — but a future tuning pass may take it to zero for the deepest rooms without contradicting anything
     * the section says, which is why it is named separately rather than folded into {@link #MIN_FAILURE}.
     */
    public static final double MIN_LOCK = 0.01;

    private CurseRemoval() {}

    /** How likely a purge is to fail in a room with this many whole steps of Warding Obelisk. */
    public static double failureChance(int obeliskSteps) {
        return floored(BASE_FAILURE, OBELISK_RELIEF_PER_STEP, obeliskSteps, MIN_FAILURE);
    }

    /**
     * How likely a failed purge is to lock the curse on for ever.
     *
     * <p><b>Conditional on the failure</b> — see the class javadoc. {@link #lockChance} is what a surface
     * should state, because it is the number a player is actually being asked to accept.
     */
    public static double lockChanceGivenFailure(int obeliskSteps) {
        return floored(BASE_LOCK, OBELISK_LOCK_RELIEF_PER_STEP, obeliskSteps, MIN_LOCK);
    }

    /**
     * The chance, all in, that committing this ritual ends with the curse locked on for ever.
     *
     * <p>The product of the two rolls, and <b>the one figure the GUI must show</b>. Section 6 requires the
     * outcome to be stated plainly before the player commits, with the current odds — and the conditional
     * figure would understate it while the failure chance alone would say nothing about it. A rare permanent
     * loss the player was warned about is tense; the same loss unannounced is a trap, and players never forgive
     * a trap.
     */
    public static double lockChance(int obeliskSteps) {
        return failureChance(obeliskSteps) * lockChanceGivenFailure(obeliskSteps);
    }

    /**
     * A chance a surface can state, as a whole percentage — <b>rounded away from zero</b>.
     *
     * <p>Different from {@code RitualRisk.successPercent} on purpose, and the difference is the whole point of
     * having a second one. The all-in lock chance is a fraction of a per cent in a well-built room, and
     * ordinary rounding would print it as {@code 0%} — which is not a small warning, it is the absence of one.
     * Anything that can happen reads as at least one.
     */
    public static int warningPercent(double chance) {
        if (chance <= 0.0) {
            return 0;
        }
        return Math.max(1, (int) Math.round(chance * 100.0));
    }

    private static double floored(double base, double reliefPerStep, int steps, double floor) {
        double relieved = base * Math.max(0.0, 1.0 - reliefPerStep * Math.max(0, steps));
        return Math.max(floor, Math.min(base, relieved));
    }
}
