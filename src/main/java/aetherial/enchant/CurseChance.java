package aetherial.enchant;

/** Separate curse rates keep Slippery Hands tuning from changing Risen and Overreach. */
public final class CurseChance {
    public static final double CHANCE = 0.10;
    public static final double SLIPPERY_HANDS = 0.25;
    private CurseChance() {}

    public static boolean triggers(double roll) {
        return triggers(roll, CHANCE);
    }

    public static boolean triggers(double roll, double chance) {
        return roll >= 0.0 && roll < chance;
    }
}
