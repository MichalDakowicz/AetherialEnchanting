package aetherial.enchant;

/**
 * How likely a use is to backlash, and what one costs.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule. This is the class every
 * balance complaint the mod ever receives will actually be about, so it has to be answerable without starting
 * a game, and it is the reason {@link BacklashTiming} was kept game-free too: the predicate and the curve are
 * the two halves of one question and a test should be able to hold both.
 *
 * <p><b>This class answers "how likely", never "is it allowed".</b> That second question is
 * {@link BacklashTiming#canBacklash}, and the separation is load-bearing rather than tidy: an enchantment that
 * cannot backlash must never reach the curve at all, because {@link #BASE_CHANCE} is non-zero and would hand a
 * vanilla-legal Sharpness V a chance of fizzling. Every caller gates on the predicate first.
 *
 * <p><b>The numbers here are provisional and this is their only home.</b> Still-open question 21 asks for the
 * chance curve, question 22 for the drain per backlash, and the tail of question 23 for how high the depleted
 * chance sits and whether it keeps scaling. What is built is the mechanism and the shape — the same way
 * {@code Integrity} was built before its pool size was chosen, and {@code StructureCurve} before its exponent.
 * None of these values is spelled out at a call site, so answering those questions is an edit to this file.
 */
public final class BacklashChance {
    /**
     * The chance carried by an enchantment that can backlash at all, before any borrowed depth is counted.
     *
     * <p>It exists because of section 9's backlash-native enchantments — Siphon, Echo, Arcing, Stasis — which
     * declare {@link BacklashTiming#BASE} and are dangerous at level one, where {@link OverCap#depthPastCap}
     * is zero. A curve that was purely a multiple of depth would give those a chance of exactly nothing, which
     * is the opposite of what declaring them dangerous was for. So the curve has a floor term and a slope
     * term, and the floor is what "dangerous at all" means.
     *
     * <p>For everything the altar merely extends this term is never seen alone: the predicate refuses those
     * below the cap, so their first roll is at depth one and already carries the slope.
     */
    public static final double BASE_CHANCE = 0.05;

    /**
     * What each level past the vanilla cap adds.
     *
     * <p>Linear in depth rather than a curve of its own, and the alternative that lost is worth stating: a
     * compounding rule — each level multiplying the safe fraction, {@code 1 - (1 - p)^depth} — is the more
     * natural probability shape, but it approaches certainty asymptotically and never reaches a number a
     * player can be told. Linear plus {@link #MAX_CHANCE} gives a sentence instead: <i>every level past the
     * cap adds five points, up to a ceiling</i>. The first thing a tuning number needs is to be understood
     * well enough to be complained about accurately.
     */
    public static final double PER_DEPTH = 0.05;

    /**
     * The chance at zero integrity: backlash turned permanent, which is the whole of the zero state.
     *
     * <p>Section 8 settled still-open 23 by refusing to invent a penalty — no attack-speed modifier, no mining
     * penalty, nothing new for a player to learn. The zero state is <em>this constant</em> and nothing else,
     * which is why the section says it cannot be built before backlash is and cannot drift away from it
     * afterwards.
     *
     * <p>How high it sits is still open. What is not open is that it stays below {@link #MAX_CHANCE}: section 8
     * requires that a hardly-usable item <i>still works, occasionally</i>, because walking home on a failing
     * pickaxe being slow and infuriating and entirely possible is exactly what separates this from breaking.
     */
    public static final double DEPLETED_CHANCE = 0.75;

    /**
     * The hardest a use can ever be to complete, at any depth and at zero integrity.
     *
     * <p><b>A rule, not a tuning number</b> — the one constant here that is not still-open. Section 8 states
     * that the item still works occasionally in its worst state, so certainty is out of range everywhere, and
     * putting the bound here rather than at the depleted branch means a deep enough item cannot climb past it
     * either.
     */
    public static final double MAX_CHANCE = 0.95;

    /**
     * Integrity spent by one backlash.
     *
     * <p>Flat rather than scaling with depth, which is a choice and not an oversight. Still-open 22 asks for
     * "drain per backlash" as a single number, and depth already pays for itself twice over — a deeper item
     * backlashes more often, and it had to be pushed further to get there. Charging more per event as well
     * would compound the two and make the deepest levels drain a pool faster than the altar can sensibly
     * refill it.
     */
    public static final int DRAIN_PER_BACKLASH = 1;

    private BacklashChance() {}

    /**
     * What a use costs in integrity, given how many enchantments fired on it.
     *
     * <p>Charged per firing, so an item borrowing from two enchantments genuinely runs dry faster than one
     * borrowing from a single enchantment — which is the only place the extra roll is allowed to show up, since
     * section 8 makes the fizzle happen once however many fired.
     *
     * @param doubled whether any of the firings was Unbreaking, whose section 7 consequence is that integrity
     *                drains double for that tick. It is resolved here rather than by whatever applies the other
     *                consequences in the world, because it is the one flavour that is arithmetic — leaving it
     *                out there would make the reported cost and the actual cost disagree.
     */
    public static int drain(int firings, boolean doubled) {
        if (firings <= 0) {
            return 0;
        }
        int base = firings * DRAIN_PER_BACKLASH;
        return doubled ? base * 2 : base;
    }

    /**
     * The chance for one enchantment, given how far past its cap it sits and whether the item has run dry.
     *
     * <p>The depleted branch takes the <em>greater</em> of the two rather than replacing the curve. That is the
     * middle reading of what still-open 21 leaves open — whether the zero state is flat or still scales — and
     * it is the one that cannot be wrong in the direction that matters: a deeply borrowed item at zero is never
     * safer than a shallow one at zero. If the answer comes back "flat", this becomes a plain return of
     * {@link #DEPLETED_CHANCE}; if it comes back "scales", the floor stays. Either edit is one line.
     *
     * @param depthPastCap from {@link OverCap#depthPastCap}. Zero is legitimate and means a backlash-native
     *                     enchantment at a level vanilla would grant.
     * @param depleted     whether the item's integrity pool is at zero.
     */
    public static double chance(int depthPastCap, boolean depleted) {
        double scaled = BASE_CHANCE + PER_DEPTH * Math.max(0, depthPastCap);
        double raw = depleted ? Math.max(DEPLETED_CHANCE, scaled) : scaled;
        return Math.clamp(raw, 0.0, MAX_CHANCE);
    }

    /**
     * Whether a roll fires against a chance.
     *
     * <p>Takes the roll rather than a random source, so the decision is testable without a game and without
     * seeding anything. {@code roll} is the usual {@code [0, 1)}.
     *
     * <p>Strictly less-than, so a chance of zero can never fire even against a roll of zero. That case cannot
     * arise while {@link #BASE_CHANCE} is positive, but the guard costs nothing and is what keeps "an
     * enchantment that cannot backlash never does" true if the floor is ever tuned to nothing.
     */
    public static boolean fires(double chance, double roll) {
        return roll < chance;
    }

    /**
     * The chance that <em>at least one</em> of several independent chances fires.
     *
     * <p>For the surfaces that have to state a single number for a whole item — the altar's warning panel and
     * the lookup screen — where an item carrying two borrowed enchantments is more dangerous than either alone
     * and a player shown only the larger of the two would be told something false.
     *
     * <p>Computed as the complement of everything missing, so it is order-independent and cannot exceed one no
     * matter how many enchantments an item carries. <b>It is deliberately not how the roll itself works:</b>
     * {@code AeBacklashRoll} rolls each enchantment separately because section 8 requires the backlash to carry
     * <i>that enchantment's</i> own flavoured consequence, and a single combined roll would have nothing to
     * attribute the consequence to. This is the display of that, not a second implementation of it.
     */
    public static double anyOf(double... chances) {
        double missing = 1.0;
        for (double chance : chances) {
            missing *= 1.0 - Math.clamp(chance, 0.0, 1.0);
        }
        return Math.clamp(1.0 - missing, 0.0, MAX_CHANCE);
    }
}
