package aetherial.structure;

/**
 * How a room full of components turns into numbers, and the <b>two different curves</b> that takes.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule and because section 2 of the
 * spec names this class's job specifically: every balance complaint the mod ever receives will be about the
 * diminishing-returns curve and the dimming factor, so both have to be answerable without starting a game.
 *
 * <p><b>Power diminishes; storage does not.</b> That is the decision this class exists to hold, and it is the
 * one thing a single curve would get wrong. Section 14 of the spec sets it out: the tenth Brazier must be worth
 * less than the second or rooms become an arms race, while a player must be able to count shelves and know
 * their library's capacity exactly as they can with chests. Diminishing storage would be incomprehensible and
 * would make a large library feel broken. So {@link #strength} and {@link #capacity} are separate functions
 * with separate shapes, and a caller has to choose — which is the point, because choosing wrongly for a new
 * component type should be a visible decision rather than a default.
 *
 * <p><b>The numbers here are provisional.</b> Still-open question 11 asks for the diminishing-returns curve and
 * the dimming factor; question 13 asks for books per shelf. What is built is the mechanism and the shape, the
 * way {@code Integrity} was built before its pool size was chosen. The constants below are the things that
 * change when those questions are answered, and they are deliberately not spelled out at any call site.
 */
public final class StructureCurve {
    /**
     * The least a component can be dimmed to. <b>Obstruction dims a component; it never disables one</b>
     * (section 2), and that rule only holds if the floor is above zero — a weight of zero is a disabled
     * component wearing a different word.
     *
     * <p>The rule matters more than the number. Vanilla's bookshelf line-of-sight check is the alternative that
     * lost: it means a decorative railing or a chandelier silently kills a component, which punishes exactly
     * the detailed building this mod is meant to encourage. Dimming means decoration has a price but never a
     * failure.
     */
    public static final double MIN_WEIGHT = 0.1;

    /**
     * The exponent of the power curve, in {@code (0, 1)}.
     *
     * <p>At {@code 0.5} the rule a player can actually hold in their head is "to reach step <i>s</i>, build
     * <i>s</i>² components": one Brazier reaches one level past the cap, four reach two, nine reach three. A
     * legible rule was preferred over a finely-tuned one for the provisional value, because the first thing
     * this number needs is to be understood well enough to be complained about accurately.
     *
     * <p>Powers of the count were chosen over a logarithm for the same reason. Both diminish forever and
     * neither caps, which is what section 2 requires, but {@code n^0.5} passes through the whole numbers at
     * whole-number counts and {@code ln(1 + n)} does not, so the logarithm has no sentence like the one above.
     */
    public static final double DIMINISHING_EXPONENT = 0.5;

    /**
     * The band a supplied exponent is clamped into, with <b>real margins at both ends rather than nominal
     * ones</b>.
     *
     * <p>The margins are the whole point and the first attempt got them wrong: clamping to just below 1 with
     * {@code 1.0 - Double.MIN_NORMAL} is arithmetically a no-op, because that expression <i>is</i> {@code 1.0}
     * in double precision, and an exponent of 1 makes power linear — the one thing section 2 forbids. A bound
     * that stops short by an amount too small to survive the subtraction enforces nothing.
     *
     * <p>So both ends stand clear of their limits by enough to still be true after the arithmetic. Below
     * {@link #MIN_EXPONENT} the curve is so flat it is a hard cap wearing a different shape, which section 2
     * forbids at the other end; at or above 1 it stops diminishing. The band is what keeps a typo in a config
     * file — still-open question 11 will make this a config value — from rewriting the mod's central rule.
     */
    public static final double MIN_EXPONENT = 0.05;

    /** The upper end of the band. See {@link #MIN_EXPONENT}; 1 would be linear, so this stands clear of it. */
    public static final double MAX_EXPONENT = 0.95;

    private StructureCurve() {}

    /** The supplied exponent, brought into the band that still describes a diminishing, uncapped curve. */
    private static double usableExponent(double exponent) {
        return Double.isNaN(exponent) ? DIMINISHING_EXPONENT : Math.clamp(exponent, MIN_EXPONENT, MAX_EXPONENT);
    }

    /**
     * Turns what the world scan measured about one component into the weight it contributes.
     *
     * <p>{@code clearness} is how unobstructed the scan found the component, where 1 is a component with
     * nothing in the way. It is clamped into {@code [MIN_WEIGHT, 1]} rather than validated, because it arrives
     * from a geometry scan over arbitrary player-built rooms: an input slightly outside the range is a rounding
     * artefact, not a bug worth throwing over while somebody is rendering a GUI. A {@code NaN} clears to the
     * floor, for the same reason — a component that cannot be measured still counts, for the least.
     */
    public static double weigh(double clearness) {
        if (Double.isNaN(clearness)) {
            return MIN_WEIGHT;
        }
        return Math.clamp(clearness, MIN_WEIGHT, 1.0);
    }

    /**
     * Adds already-weighed components into the effective count the power curve is measured against.
     *
     * <p><b>Weights are summed before the curve is applied, not curved individually and then summed.</b> The
     * alternative — sort the components brightest first and give the <i>i</i>-th one the <i>i</i>-th marginal
     * return — was rejected twice over. It makes the result depend on an ordering that has no meaning in a
     * room where components are placed freely, and it is discontinuous: a component dimming slightly could
     * swap two places in the sort and move the total by more than the dimming did. Summing first makes "two
     * half-dimmed components are worth one clear one" exactly true, which is a sentence a player can be told.
     */
    public static double effectiveCount(double... weights) {
        double total = 0.0;
        for (double weight : weights) {
            total += weigh(weight);
        }
        return total;
    }

    /** How many whole, unobstructed components are worth this much effective count. The scan's own unit. */
    public static double strength(double effectiveCount) {
        return strength(effectiveCount, DIMINISHING_EXPONENT);
    }

    /**
     * The power curve: unbounded, and every further component adds less than the last, forever.
     *
     * <p>Both halves are required by section 2 and they pull against each other, which is why this is a power
     * of the count rather than anything that saturates. A hard cap would mean every serious player builds to
     * exactly N and stops; the accepted cost of having none is that a player is never certain they are done.
     *
     * <p>The exponent is clamped into {@link #MIN_EXPONENT}..{@link #MAX_EXPONENT} rather than rejected. It is
     * still-open question 11 and will become a config value, and a tuning number must never be able to crash a
     * world — an exponent of 1 would quietly turn power linear and one above it would make rooms accelerate.
     */
    public static double strength(double effectiveCount, double exponent) {
        if (!(effectiveCount > 0.0)) {
            return 0.0;
        }
        return Math.pow(effectiveCount, usableExponent(exponent));
    }

    /**
     * The whole steps that much power has earned — levels past the cap, enchantments off per ritual, offerings
     * fused per ritual.
     *
     * <p>Floored, not rounded. A capability a player has only most of is a capability they do not have, and
     * rounding up would hand out the tenth level past the cap to a room that had built for nine and a half.
     */
    public static int steps(double effectiveCount) {
        return (int) Math.floor(strength(effectiveCount));
    }

    /**
     * The effective count a room needs before {@code step} is reached — the inverse of {@link #steps}.
     *
     * <p>This is what the GUI panel of section 2 is built on. A free-placement structure has no "pattern
     * complete" moment and no way for a player to reason about it unaided, so the panel has to answer <i>what
     * do I not have yet</i>, and it cannot do that from a total alone. Section 2 calls that feedback mandatory
     * rather than a nicety, which is why the inverse is shipped beside the curve instead of being left for the
     * screen to work out and get subtly wrong.
     */
    public static double countForStep(int step, double exponent) {
        if (step <= 0) {
            return 0.0;
        }
        return Math.pow(step, 1.0 / usableExponent(exponent));
    }

    /** {@link #countForStep(int, double)} at the provisional exponent. */
    public static double countForStep(int step) {
        return countForStep(step, DIMINISHING_EXPONENT);
    }

    /**
     * What one more clear component would add at this point on the curve, for the GUI panel's "what each type
     * contributes" line.
     *
     * <p>The marginal return, not the total, because the total answers a question the player did not ask. A
     * room already holding nine Braziers gains very little from the tenth, and the panel saying so is what
     * stops a player building twenty of them and then reporting the mod as broken.
     */
    public static double marginal(double effectiveCount) {
        return strength(effectiveCount + 1.0) - strength(effectiveCount);
    }

    /**
     * Storage capacity: <b>linear in whole components</b>, and the one deliberate exception to everything
     * above.
     *
     * <p>Counted, not weighed — an obstructed shelf holds its full share, and no geometry in the room changes
     * that number. A library whose size changed because a torch was placed near it would be exactly the
     * incomprehensible storage section 14 rules out, and "your library shrank and some books are inaccessible"
     * has no good reading. Power is where geometry is allowed to matter.
     *
     * <p>This was written as a deliberate departure from section 2's blanket dimming rule, and flagged as a
     * spec defect for the user to settle. <b>They settled it the other way round:</b> a shelf always stores the
     * same amount, so dimming it would make no sense — the rule is about power, and storage is not that kind of
     * quantity. So this is not an exception to anything. Both sections now say so, and the weights deliberately
     * have no parameter to enter by: {@code capacity} takes a count, not an effective count, and a caller
     * holding weights has nowhere to put them.
     *
     * <p>The arithmetic is done in {@code long} and saturated. A capacity is multiplied by a datapack number
     * and a block count a player controls, and an overflow there would not read as "too many shelves" — it
     * would read as a library that silently went negative.
     */
    public static int capacity(int components, int perComponent) {
        if (components <= 0 || perComponent <= 0) {
            return 0;
        }
        return (int) Math.min((long) components * (long) perComponent, Integer.MAX_VALUE);
    }
}
