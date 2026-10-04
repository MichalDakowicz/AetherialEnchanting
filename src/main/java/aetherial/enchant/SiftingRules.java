package aetherial.enchant;

/** Chance and equal-weight item pools without game dependencies. */
public final class SiftingRules {
    public enum Bonus {
        CLAY_BALL, FLINT, BONE, BONE_MEAL, COPPER_NUGGET, IRON_NUGGET, GOLD_NUGGET
    }

    private static final Bonus[] POOL = Bonus.values();

    private SiftingRules() {}

    public static double chance(int level) {
        return switch (level) {
            case 1 -> 0.15;
            case 2 -> 0.30;
            case 3 -> 0.45;
            default -> 0.0;
        };
    }

    public static int poolSize(int level) {
        return switch (level) {
            case 1 -> 4;
            case 2 -> 5;
            case 3 -> 7;
            default -> 0;
        };
    }

    public static Bonus bonus(int level, double chanceRoll, int poolIndex) {
        int size = poolSize(level);
        if (size == 0 || chanceRoll >= chance(level)) return null;
        if (poolIndex < 0 || poolIndex >= size) throw new IndexOutOfBoundsException(poolIndex);
        return POOL[poolIndex];
    }
}
