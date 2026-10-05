package aetherial.enchant;

/** Game-free defaults and arithmetic for Frostbite's server tuning. */
public final class FrostbiteRules {
    public static final double DEFAULT_SLOW_I = 0.15;
    public static final double DEFAULT_SLOW_II = 0.25;
    public static final double DEFAULT_SLOW_III = 0.35;
    public static final int DEFAULT_SLOW_TICKS = 60;
    public static final double DEFAULT_FREEZE_CHANCE = 0.10;
    public static final int DEFAULT_FREEZE_TICKS = 40;
    public static final float DEFAULT_SHATTER_DAMAGE = 4.0F;
    public static final float DEFAULT_SHARD_DAMAGE = 2.0F;
    public static final double DEFAULT_SHARD_RADIUS = 3.0;

    private FrostbiteRules() {}

    public static double slowFraction(int level, double first, double second, double third) {
        return switch (level) {
            case 1 -> first;
            case 2 -> second;
            default -> level >= 3 ? third : 0.0;
        };
    }

    public static boolean freezes(int level, boolean boss, double chance, double roll) {
        return level >= 3 && !boss && roll < chance;
    }

    public static boolean active(long now, long expiresAt) {
        return now < expiresAt;
    }

    public static boolean inShardRange(double distanceSquared, double radius) {
        return distanceSquared <= radius * radius;
    }
}
