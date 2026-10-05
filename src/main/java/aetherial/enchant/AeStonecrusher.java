package aetherial.enchant;

/** Pure speed rule shared by the mining event and its unit tests. */
public final class AeStonecrusher {
    public static final float MIN_HARDNESS = 20.0F;

    private AeStonecrusher() {}

    public static float adjustedSpeed(float currentSpeed, float hardness, boolean correctPickaxe,
                                      int level, double multiplier) {
        if (!correctPickaxe || level < 1 || level > 3 || !(hardness >= MIN_HARDNESS)
            || !Double.isFinite(multiplier) || multiplier < 1.0) {
            return currentSpeed;
        }

        return (float) (currentSpeed * multiplier);
    }
}
