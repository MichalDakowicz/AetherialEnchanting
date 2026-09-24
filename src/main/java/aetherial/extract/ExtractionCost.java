package aetherial.extract;

/**
 * What one extraction costs in essence, and what an aetherial-tier extraction costs in experience points.
 *
 * <p>Section 5 fixes two things about this and leaves the rest open. Extraction is <b>lossless</b> — the player
 * gets exactly what was on the item — and it is paid in <b>essence</b> rather than in degradation,
 * because lossy extraction reads as punitive and players respond by never extracting anything, which kills the
 * feature and the library with it.
 *
 * <p>It also names the risk the feature accepts, and that risk is what shapes the numbers here: <i>enchantments
 * become fully liquid, and the vanilla enchanting table stops mattering once a player's library is stocked</i>.
 * So the price <b>scales with the level being pulled</b>. A flat price would make stripping a maxed item the
 * cheapest route to a top-tier book, which is exactly the liquidity the section warns about; a scaling one
 * makes the library a place to keep what you earned rather than a laundry for it.
 *
 * <p><b>When XP applies, charged in experience points, not levels.</b> Ordinary vanilla levels cost only essence
 * to remove; over-cap levels and this mod's own enchantments also cost XP. The reasoning is in
 * {@link ExperiencePoints}: a level is not a fixed quantity, so a price in levels costs a level-40 player many
 * times what it costs a level-5 one for the same service.
 *
 * <p><b>The numbers here are provisional and this is their only home.</b> None of them is spelled out at a call
 * site, so a tuning pass is an edit to this file — the same rule {@code BacklashChance} and {@code NativePowers}
 * are under, and for the same reason: the balance complaints this mod receives should be answerable without
 * starting a game.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule.
 */
public final class ExtractionCost {
    /**
     * What any extraction costs in essence before the level is counted.
     *
     * <p>A floor rather than a slope alone, so that pulling a level-one enchantment is still a transaction and
     * not a free tidy-up. The same shape, and the same argument, as {@code BacklashChance.BASE_CHANCE}.
     */
    public static final int ESSENCE_BASE = 4;

    /** What each level of the enchantment adds on top. Linear, for the reason the class javadoc gives. */
    public static final int ESSENCE_PER_LEVEL = 6;

    /** The experience floor, in points. Roughly a level's worth early on, and a fraction of one late. */
    public static final int EXPERIENCE_BASE = 20;

    /**
     * Experience per level of the enchantment, in points.
     *
     * <p>Deliberately steeper than the essence slope. Essence is the mod's own currency and a player's stock of
     * it is a thing the mod controls; experience is vanilla's, is easier to farm at scale, and is the half of
     * the price a late-game player will feel least. Loading more of the scaling onto it keeps the total price
     * rising visibly across the levels without making the essence half unaffordable early.
     */
    public static final int EXPERIENCE_PER_LEVEL = 25;

    private ExtractionCost() {}

    /** The essence one enchantment at this level costs to pull. */
    public static int essenceFor(int level) {
        return ESSENCE_BASE + ESSENCE_PER_LEVEL * Math.max(1, level);
    }

    /** The experience, in points, one aetherial-tier enchantment at this level costs to pull. */
    public static int experienceFor(int level) {
        return EXPERIENCE_BASE + EXPERIENCE_PER_LEVEL * Math.max(1, level);
    }

    /**
     * The essence for a whole ritual: the sum of its parts.
     *
     * <p><b>Summed rather than discounted for a batch</b>, and that is a decision. A room with four Unbinding
     * Stones can pull four enchantments at once, and it would be natural to make the batch cheaper than four
     * separate rituals — but the stones already pay for themselves in <i>tempo</i>, which is the currency
     * section 8 chose for the mod, and adding a price break would mean the same four enchantments cost
     * different amounts depending on how the player happened to click. Same substance, same price.
     */
    public static int essenceForAll(int... levels) {
        int total = 0;
        for (int level : levels) {
            total += essenceFor(level);
        }
        return total;
    }

    /** The experience for a batch of aetherial-tier enchantments, in points. */
    public static int experienceForAll(int... levels) {
        int total = 0;
        for (int level : levels) {
            total += experienceFor(level);
        }
        return total;
    }

    /**
     * What the base price is multiplied by before depth is counted, in section 5's over-cap ritual.
     *
     * <p><b>A multiplier on the ordinary price rather than a second cost function</b>, and that is the decision
     * this pair of constants encodes. Two independent curves would drift apart on the first tuning pass, and
     * the sentence the mod wants to be able to say is <i>this is the same pull, several times over</i> — which
     * a multiplier states and an unrelated formula only approximates. It also means every future edit to
     * {@link #ESSENCE_PER_LEVEL} and its neighbours reaches both operations, so a level that got dearer to pull
     * cannot quietly get cheaper to gamble on.
     */
    public static final int RITUAL_FACTOR = 3;

    /**
     * What each level past the vanilla cap adds to that multiplier.
     *
     * <p>So depth one is five times an ordinary pull, depth two seven, depth three nine. Section 5 names the
     * risk the numbers must watch — <i>enchantments become fully liquid, and the vanilla enchanting table stops
     * mattering</i> — and over-cap levels are the half of that where liquidity does the most damage, because a
     * deep level is the mod's whole progression curve wearing a book's shape. The price climbing faster than
     * the level does is what keeps the cheapest route to a Sharpness VIII being to build the room that makes
     * one.
     */
    public static final int RITUAL_FACTOR_PER_DEPTH = 2;

    /**
     * The essence one over-cap level costs to pull, as section 5's ritual.
     *
     * <p><b>It is a stake, not a fee.</b> Section 5: on failure nothing is removed and nothing is destroyed,
     * and the player loses exactly this and the experience beside it. That is deliberate and is what makes the
     * gamble one a player will actually take — a failure that cost the item would be a feature nobody touches
     * twice.
     */
    public static int ritualEssenceFor(int level, int depth) {
        return essenceFor(level) * ritualFactor(depth);
    }

    /** The experience, in points, one over-cap level costs to pull. Also a stake — see {@link #ritualEssenceFor}. */
    public static int ritualExperienceFor(int level, int depth) {
        return experienceFor(level) * ritualFactor(depth);
    }

    /**
     * The multiplier at a depth.
     *
     * <p>Clamped at one rather than rejecting a zero, because the caller that could pass one has already been
     * refused by {@code OverCapVerdict} — and a price function that threw would turn a screen drawing a figure
     * for a row it should not have drawn into a crash instead of a wrong number.
     */
    private static int ritualFactor(int depth) {
        return RITUAL_FACTOR + RITUAL_FACTOR_PER_DEPTH * Math.max(1, depth);
    }
}
