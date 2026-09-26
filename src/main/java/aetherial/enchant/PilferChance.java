package aetherial.enchant;

/** Pilfer's settled three-level range, shared by its definition and its server roll. */
public final class PilferChance {
    public static final int MAX_LEVEL = 3;
    private static final int PERCENT_PER_LEVEL = 5;
    private static final int SWEEP_PERCENT = 10;

    private PilferChance() {}

    public static boolean eligible(int level, boolean sweep) {
        return level > 0 && (!sweep || level >= MAX_LEVEL);
    }

    public static int percent(int level, boolean sweep) {
        if (!eligible(level, sweep)) {
            return 0;
        }
        return sweep ? SWEEP_PERCENT : Math.clamp(level, 0, MAX_LEVEL) * PERCENT_PER_LEVEL;
    }
}
