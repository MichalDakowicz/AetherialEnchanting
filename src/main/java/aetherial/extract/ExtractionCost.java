package aetherial.extract;

/**
 * What one extraction costs, in essence and in experience points.
 *
 * <p>Section 5 fixes two things about this and leaves the rest open. Extraction is <b>lossless</b> — the player
 * gets exactly what was on the item — and it is paid in <b>essence and XP</b> rather than in degradation,
 * because lossy extraction reads as punitive and players respond by never extracting anything, which kills the
 * feature and the library with it.
 *
 * <p>It also names the risk the feature accepts, and that risk is what shapes the numbers here: <i>enchantments
 * become fully liquid, and the vanilla enchanting table stops mattering once a player's library is stocked</i>.
 * So the price <b>scales with the level being pulled</b>. A flat price would make stripping a maxed item the
 * cheapest route to a top-tier book, which is exactly the liquidity the section warns about; a scaling one
 * makes the library a place to keep what you earned rather than a laundry for it.
 *
 * <p><b>Charged in experience points, not levels.</b> The user's call, and the reasoning is in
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

    /** The experience, in points, one enchantment at this level costs to pull. */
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

    /** The experience for a whole ritual, in points. Summed, for the reason {@link #essenceForAll} gives. */
    public static int experienceForAll(int... levels) {
        int total = 0;
        for (int level : levels) {
            total += experienceFor(level);
        }
        return total;
    }
}
