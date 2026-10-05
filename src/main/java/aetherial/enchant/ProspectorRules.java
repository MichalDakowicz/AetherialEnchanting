package aetherial.enchant;

/** Game-free reveal timing and probability. */
public final class ProspectorRules {
    public static final int RADIUS = 8;
    public static final int REVEAL_TICKS = 60;
    public static final int COOLDOWN_TICKS = 100;

    private ProspectorRules() {}

    public static double chance(int level) {
        return level <= 0 ? 0.0 : Math.min(level, 3) * 5 / 100.0;
    }

    public static boolean activates(int level, double roll) {
        return roll >= 0.0 && roll < chance(level);
    }

    public static boolean active(long now, long until) {
        return now < until;
    }
}
