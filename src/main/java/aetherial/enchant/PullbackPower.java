package aetherial.enchant;

public final class PullbackPower {
    public static final int MAX_LEVEL = 3;
    public static final int FULL_DRAW_TICKS = 20;
    public static final int OVERDRAW_TICKS = 20;
    public static final float SPEED_BONUS_PER_LEVEL = 0.20F;
    public static final float DAMAGE_BONUS_PER_LEVEL = 0.10F;

    private PullbackPower() {}

    public static float overdrawProgress(float heldTicks) {
        return Math.clamp((heldTicks - FULL_DRAW_TICKS) / OVERDRAW_TICKS, 0.0F, 1.0F);
    }

    public static float multiplier(int level, int heldTicks) {
        if (level <= 0 || heldTicks <= FULL_DRAW_TICKS) {
            return 1.0F;
        }

        // Pullback has no over-cap ladder. Cap component-edited levels too, or /enchant can turn the
        // promised 60% ceiling into an unbounded projectile speed boost.
        int effectiveLevel = Math.min(level, MAX_LEVEL);
        return 1.0F + effectiveLevel * SPEED_BONUS_PER_LEVEL * overdrawProgress(heldTicks);
    }

    public static float damageVelocityScale(int level, int heldTicks) {
        if (level <= 0 || heldTicks <= FULL_DRAW_TICKS) {
            return 1.0F;
        }

        int effectiveLevel = Math.min(level, MAX_LEVEL);
        float oldSpeed = 1.0F + effectiveLevel * DAMAGE_BONUS_PER_LEVEL * overdrawProgress(heldTicks);
        return oldSpeed / multiplier(level, heldTicks);
    }
}
