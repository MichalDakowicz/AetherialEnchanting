package aetherial.enchant;

/**
 * The odds that breaking one log with Timber fells the whole tree, by level.
 *
 * <p>Cellar {@code 26f83fce}, settled with the user on 2026-09-30: <b>20 / 40 / 60 / 80 per cent</b> at levels I
 * to IV, and <b>certainty at V</b>. IV is the top of the base range and V is the aetherial level, past it, so
 * the only way to a guaranteed fell is the over-cap one, with the backlash that comes with it. That is the
 * mod's own sentence applied to a single number: the base range never promises, and certainty is borrowed.
 *
 * <p>A table rather than a formula, because each level's odds can be retuned independently without changing
 * the rules for the other levels.
 * The chance is the <i>only</i> thing a level changes; the felling itself is the same at every one.
 *
 * <p>Game-free and unit-tested. Provisional in the same sense as {@link UtilityPowers}: settled as numbers, not
 * yet played.
 */
public final class TimberChance {
    /** The top of the base range; the level after it is the aetherial one. */
    public static final int BASE_MAX_LEVEL = 4;

    /** The aetherial level, and the ceiling the datapack declares for it. */
    public static final int CEILING = 5;

    private static final double[] CHANCE = {0.2, 0.4, 0.6, 0.8, 1.0};

    private TimberChance() {}

    /**
     * The chance that a break fells the tree, in {@code [0, 1]}.
     *
     * <p>Zero at level zero, so a tool without the enchantment never rolls. The level is clamped at the ceiling
     * before it indexes the table, so a datapack-granted level past it is certainty rather than an error.
     */
    public static double chance(int level) {
        if (level <= 0) {
            return 0.0;
        }
        return CHANCE[Math.min(level, CEILING) - 1];
    }

    /**
     * Whether a roll fells the tree. Strictly less-than, so a certain chance is never missed by a roll and a
     * roll of exactly the chance is a miss — the same convention {@link BacklashChance#fires} uses, and the one
     * that lets a test hold the roll at {@code 1.0} to mean "never" whatever the table says.
     */
    public static boolean fells(int level, double roll) {
        return roll < chance(level);
    }
}
