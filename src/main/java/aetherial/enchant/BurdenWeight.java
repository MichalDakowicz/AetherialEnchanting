package aetherial.enchant;

/** Held time belongs to the player, so exchanging two cursed stacks cannot reset the cost. */
public final class BurdenWeight {
    public static final int RAMP_TICKS = 60 * 20;
    public static final double MAX_PENALTY = 0.30;
    private BurdenWeight() {}

    public static int next(int ticks, boolean held) {
        return held ? Math.min(Math.max(0, ticks), RAMP_TICKS - 1) + 1 : 0;
    }

    public static double penalty(int ticks) {
        return MAX_PENALTY * Math.clamp(ticks, 0, RAMP_TICKS) / RAMP_TICKS;
    }
}
