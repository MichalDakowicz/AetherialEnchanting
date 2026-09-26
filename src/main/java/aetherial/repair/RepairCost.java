package aetherial.repair;

/** Provisional altar repair tuning. The restored wear, rather than the item's maximum, sets the essence price. */
public final class RepairCost {
    public static final int WEAR_PER_ESSENCE = 32;

    private RepairCost() {}

    public static int materialRepair(int maxDamage) {
        return Math.max(1, maxDamage / 4);
    }

    public static int essence(int restored) {
        return restored <= 0 ? 0 : Math.max(1, (int) (((long) restored + WEAR_PER_ESSENCE - 1) / WEAR_PER_ESSENCE));
    }
}
