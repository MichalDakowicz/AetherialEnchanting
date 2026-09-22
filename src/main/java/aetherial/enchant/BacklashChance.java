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
 * chance sits and whether it keeps scaling. Question 25 <i>is</i> answered — the stabiliser reduces
 * backlash chance rather than its severity or its drain — and the answer landing here rather than in a
 * class of its own is the whole content of it. What is built is the mechanism and the shape — the same way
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
     * How much of a backlash chance one level of Grounding takes away, on an item that still has integrity.
     *
     * <p>Section 9's stabiliser, and still-open 25 asked which of three things it reduces — chance, severity or
     * drain. <b>The answer is chance: fewer firings, each costing exactly what one costs now.</b> That is why it
     * is a term in this class and nowhere else; the other two readings would have put it in
     * {@link #DRAIN_PER_BACKLASH} or in {@code BacklashEffects}, and both would have made the stabiliser a
     * second set of numbers to tune against these ones.
     *
     * <p><b>Multiplicative rather than subtractive, and that is forced rather than tidy.</b> A flat subtraction
     * of anything at or above {@link #BASE_CHANCE} would take a backlash-native enchantment at level one to
     * exactly zero — a stabiliser that makes Siphon perfectly safe is a stabiliser that deletes half of section
     * 9. It would also be worth wildly different amounts at different depths: five points off a chance of six
     * is near-immunity, and five points off a chance of forty is barely felt. A proportion is the same promise
     * everywhere, and it is a sentence a player can be told — <i>a quarter of the danger, per level</i>.
     */
    public static final double GROUNDING_PER_LEVEL = 0.25;

    /**
     * The same, once the pool is dry — deliberately weaker.
     *
     * <p>The user's answer to whether Grounding reaches into the zero state was "yes, but with a smaller
     * percentage", and both halves of that carry weight. <b>Yes</b>, because an enchantment that silently stops
     * working at the exact moment a player most wants it is one the altar panel cannot honestly describe, and
     * because the zero state <i>is</i> backlash — an enchantment that fights backlash and not that would be
     * fighting a definition rather than a mechanic. <b>Smaller</b>, because the pool is the budget: a Grounding
     * that blunted zero integrity as hard as it blunts the curve would make running dry a thing to shrug at,
     * and the pool would stop being the thing the mod is about.
     */
    public static final double GROUNDING_PER_LEVEL_DEPLETED = 0.10;

    /**
     * The most Grounding can ever take away, however many levels of it an item carries.
     *
     * <p><b>A rule, not a tuning number</b> — the mirror of {@link #MAX_CHANCE}, and it exists for the same
     * reason read backwards. Certainty is out of range because section 8 requires a ruined item to still work
     * occasionally; safety was out of range because an item that can never backlash is an item with no
     * borrowed power on it. It also means a tuning pass cannot push {@link #GROUNDING_PER_LEVEL} past a third
     * and quietly hand out immunity — the arithmetic would go negative and the clamp is what catches it.
     *
     * <p><b>The second half of that is no longer the shipped rule, and the reason is worth keeping.</b> The
     * user decided Grounding at {@link #cancelsAt()} cancels backlash outright, which is exactly the immunity
     * this clamp was written to refuse — so the clamp is now what {@code cancelEnabled == false} restores
     * rather than an invariant of the mod. The sentence it was protecting survives anyway, and by a better
     * route: {@link #GROUNDING_CANCELLED_DEPLETED_CHANCE} means a dry pool can still turn on the most
     * grounded item in the game, so <i>the loan is always owed</i> is still literally true. What changed is
     * that the loan is collected at the moment the budget runs out rather than continuously.
     */
    public static final double MIN_GROUNDING_FACTOR = 0.10;

    /**
     * What a dry pool still costs an item whose Grounding has cancelled everything else.
     *
     * <p><b>This constant is the whole reason the cancel does not break the mod's sentence.</b> The user's
     * answer was that a dry pool still backlashes "but with a very small chance of it happening", and both
     * halves are load-bearing. Without the residual, a Grounding at {@link #cancelsAt()} would make integrity
     * stop being a resource — the pool could run dry and nothing would ever come of it, which is the exact
     * outcome {@link #GROUNDING_PER_LEVEL_DEPLETED} was introduced to prevent. With it, <i>the loan is always
     * owed</i> stays literally true at every level of Grounding the mod can grant: the item can still turn on
     * you, just rarely, and running dry is still a thing that happened to you.
     *
     * <p><b>Flat, and deliberately not scaled by depth.</b> The cancel is total for the curve, so letting
     * depth back in through the dry branch would mean a deeply borrowed item at zero was meaningfully more
     * dangerous than a shallow one — reintroducing, in the one place it still applied, the slope the player
     * was told their Grounding had removed. One number is also the only shape that can be stated honestly on
     * the lookup screen without a second curve to explain.
     *
     * <p>Provisional, like everything else here. It is set at {@link #BASE_CHANCE} deliberately rather than
     * coincidentally: the floor term is already the mod's answer to "dangerous at all, but only just", and
     * reusing it means a tuning pass on what "barely dangerous" feels like moves both together.
     */
    public static final double GROUNDING_CANCELLED_DEPLETED_CHANCE = BASE_CHANCE;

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
     * <p><b>Grounding is applied last, to the finished number rather than to the floor or the slope.</b> That
     * is what makes it one term instead of three: it takes a share of whatever danger the item ended up with,
     * so it cuts a backlash-native enchantment at depth zero and a deeply borrowed Unbreaking by the same
     * proportion, and a retune of the curve does not silently change what the stabiliser is worth.
     *
     * @param depthPastCap   from {@link OverCap#depthPastCap}. Zero is legitimate and means a backlash-native
     *                       enchantment at a level vanilla would grant.
     * @param depleted       whether the item's integrity pool is at zero.
     * <p><b>The cancel is checked before the curve, not folded into it.</b> Multiplying by a factor of zero
     * would give the same answer on a healthy pool and the wrong one on a dry pool, where the result is a
     * flat residual rather than a share of anything — so the branch is what makes
     * {@link #GROUNDING_CANCELLED_DEPLETED_CHANCE} expressible at all. Reading it first also means the
     * cancelled case never touches {@link #MIN_GROUNDING_FACTOR}, which is the clamp it exists to override.
     *
     * @param groundingLevel the level of Grounding on the same item, or zero for none. Per item and not per
     *                       enchantment: it sits in its own slot and pays for itself by taking one, so it
     *                       protects everything on the item rather than being bought against one enchantment.
     * @param cancelEnabled  whether the world lets the deepest Grounding cancel backlash outright —
     *                       {@code AeConfig.fullGroundingCancelsBacklash()} at every real call site, and a
     *                       plain argument here so this class needs neither Minecraft nor NeoForge to be
     *                       tested against both settings.
     */
    public static double chance(int depthPastCap, boolean depleted, int groundingLevel, boolean cancelEnabled) {
        if (cancels(groundingLevel, cancelEnabled)) {
            return depleted ? GROUNDING_CANCELLED_DEPLETED_CHANCE : 0.0;
        }
        double scaled = BASE_CHANCE + PER_DEPTH * Math.max(0, depthPastCap);
        double raw = depleted ? Math.max(DEPLETED_CHANCE, scaled) : scaled;
        return Math.clamp(raw * groundingFactor(groundingLevel, depleted), 0.0, MAX_CHANCE);
    }

    /**
     * The level of Grounding at which the stabiliser's own arithmetic reaches nothing.
     *
     * <p><b>Derived rather than written down, and that is the point.</b> {@link #GROUNDING_PER_LEVEL} takes a
     * quarter of the danger per level, so the fourth level is where {@code 1 - 0.25 × level} lands on exactly
     * zero — the cancel is not a new rule bolted onto the curve but the curve being allowed to terminate
     * where it always wanted to. Computing it here means a tuning pass on the per-level share moves the
     * cancelling level with it, instead of leaving a hardcoded 4 that quietly stops meaning "where the curve
     * runs out".
     *
     * <p>It is also what Grounding's declared ceiling is set to, and {@code BacklashChanceTest} asserts the
     * two agree: a ceiling below this would make the cancel unreachable, and one above it would sell a player
     * levels that buy nothing.
     */
    public static int cancelsAt() {
        return (int) Math.ceil(1.0 / GROUNDING_PER_LEVEL);
    }

    /**
     * Whether this much Grounding cancels backlash outright, given whether the world allows it to.
     *
     * <p>A predicate rather than a factor of zero, because it is the question the surfaces actually have. The
     * altar panel and the lookup screen want to say <i>this item cannot backlash</i>, and deriving that from a
     * returned {@code 0.0} would mean every reader re-implementing the comparison — and getting a different
     * answer on a dry pool, where the chance is deliberately not zero but the enchantment has still cancelled
     * everything it was ever going to.
     *
     * <p>{@code cancelEnabled} is {@code AeConfig.fullGroundingCancelsBacklash()} at every real call site. It
     * is a parameter so this class stays free of {@code net.minecraft} and of NeoForge, per the workspace
     * rule, and so a test can hold both settings without a game.
     */
    public static boolean cancels(int groundingLevel, boolean cancelEnabled) {
        return cancelEnabled && groundingLevel >= cancelsAt();
    }

    /**
     * The share of the danger that survives this much Grounding — one, for an item carrying none.
     *
     * <p>Split out rather than inlined because it is the half of the curve a stabiliser tuning pass actually
     * touches, and because it is the shape a surface wants to state on its own: the altar panel has to be able
     * to say <i>this takes half the danger away</i> without recomputing a chance to compare against.
     *
     * <p>A level of zero returns exactly one rather than going through the arithmetic, so an item with no
     * Grounding on it is bit-for-bit the chance it had before this term existed. That matters more than it
     * looks: every existing test of the curve is a test of the ungrounded case, and a rounding difference
     * there would have made this change unfalsifiable.
     */
    public static double groundingFactor(int groundingLevel, boolean depleted) {
        if (groundingLevel <= 0) {
            return 1.0;
        }
        double perLevel = depleted ? GROUNDING_PER_LEVEL_DEPLETED : GROUNDING_PER_LEVEL;
        return Math.max(MIN_GROUNDING_FACTOR, 1.0 - perLevel * groundingLevel);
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
