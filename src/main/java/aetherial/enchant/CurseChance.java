package aetherial.enchant;

/** The settled chance for Slippery Hands, Risen and Overreach; no level scaling. */
public final class CurseChance {
    public static final double CHANCE = 0.10;
    private CurseChance() {}

    public static boolean triggers(double roll) {
        return roll >= 0.0 && roll < CHANCE;
    }
}
