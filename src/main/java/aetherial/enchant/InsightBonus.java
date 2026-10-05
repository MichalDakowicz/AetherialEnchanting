package aetherial.enchant;

/** Charge gate and fractional XP arithmetic, kept independent of Minecraft for direct tests. */
public final class InsightBonus {
    public static final float MINIMUM_CHARGE = 0.9F;

    private InsightBonus() {}

    public static double defaultRate(int level) {
        return switch (level) {
            case 1 -> 0.25;
            case 2 -> 0.50;
            case 3 -> 0.75;
            default -> 0.0;
        };
    }

    public static boolean qualifies(float charge, int level, boolean swordOrAxe, int baseExperience) {
        return charge >= MINIMUM_CHARGE && level >= 1 && level <= 3 && swordOrAxe && baseExperience > 0;
    }

    public static int extraExperience(int baseExperience, double rate, double roll) {
        if (baseExperience <= 0 || !Double.isFinite(rate) || rate <= 0.0) return 0;
        double exact = Math.min((double) Integer.MAX_VALUE - baseExperience, baseExperience * rate);
        int whole = (int) exact;
        return roll < exact - whole ? whole + 1 : whole;
    }
}
