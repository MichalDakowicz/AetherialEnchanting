package aetherial.enchant;

public final class PullbackPower {
    public static final int MAX_LEVEL = 3;
    public static final int FULL_DRAW_TICKS = 20;
    public static final int OVERDRAW_TICKS = 20;
    public static final float BONUS_PER_LEVEL = 0.10F;

    private PullbackPower() {}

    public static float multiplier(int level, int heldTicks) {
        if (level <= 0 || heldTicks <= FULL_DRAW_TICKS) {
            return 1.0F;
        }

        int extraTicks = Math.min(heldTicks - FULL_DRAW_TICKS, OVERDRAW_TICKS);
        // Pullback has no over-cap ladder. Cap component-edited levels too, or /enchant can turn the
        // promised 30% ceiling into an unbounded projectile speed boost.
        int effectiveLevel = Math.min(level, MAX_LEVEL);
        return 1.0F + effectiveLevel * BONUS_PER_LEVEL * extraTicks / OVERDRAW_TICKS;
    }
}
