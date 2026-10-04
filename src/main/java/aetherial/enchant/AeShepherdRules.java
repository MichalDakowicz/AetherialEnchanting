package aetherial.enchant;

/** Game-free chance, reach, and bleeding cadence for Shepherd. */
public final class AeShepherdRules {
    public static final int BLEED_PULSES = 10;
    public static final int BLEED_INTERVAL_TICKS = 20;
    public static final float BLEED_DAMAGE_PER_PULSE = 0.4F;

    private AeShepherdRules() {}

    public static double bonusChance(int level) {
        return switch (level) {
            case 1 -> 0.20;
            case 2 -> 0.35;
            case 3 -> 0.50;
            default -> 0.0;
        };
    }

    public static boolean bonusWool(int level, double roll) {
        return roll < bonusChance(level);
    }

    public static double nearbyRadius(int level) {
        return switch (level) {
            case 2 -> 3.0;
            case 3 -> 5.0;
            default -> 0.0;
        };
    }

    public static boolean inReach(int level, double distanceSquared) {
        double radius = nearbyRadius(level);
        return radius > 0.0 && distanceSquared <= radius * radius;
    }
}
