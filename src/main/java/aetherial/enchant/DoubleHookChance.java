package aetherial.enchant;

/** One extra loot-table roll, with a 10% step at each of three levels. */
public final class DoubleHookChance {
    public static final int MAX_LEVEL = 3;

    private DoubleHookChance() {}

    public static float chance(int level) {
        return Math.clamp(level, 0, MAX_LEVEL) * 0.1F;
    }
}
