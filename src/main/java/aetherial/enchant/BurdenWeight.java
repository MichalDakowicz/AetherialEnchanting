package aetherial.enchant;

/** Held time belongs to the player, so exchanging two cursed stacks cannot reset the cost. */
public final class BurdenWeight {
    public static final int RAMP_TICKS = 30 * 20;
    public static final double MAX_PENALTY = 0.60;
    public static final double MAX_JUMP_HEIGHT_PENALTY = 0.50;
    private BurdenWeight() {}

    public static int next(int ticks, boolean held) {
        return held ? Math.min(Math.max(0, ticks), RAMP_TICKS - 1) + 1 : 0;
    }

    public static double penalty(int ticks) {
        return MAX_PENALTY * Math.clamp(ticks, 0, RAMP_TICKS) / RAMP_TICKS;
    }

    /**
     * Height is not launch velocity. Vanilla moves before subtracting gravity and applying drag, so even
     * a square-root velocity multiplier misses the requested height. Invert that discrete ascent instead.
     */
    public static double jumpVelocity(double launch, double heightPenalty, double gravity, double drag) {
        if (launch <= 0.0 || heightPenalty <= 0.0) return launch;
        heightPenalty = Math.clamp(heightPenalty, 0.0, 1.0);
        // Zero/negative gravity has no normal ballistic apex. Keep that nonstandard jump lower without
        // allowing a custom dimension's physics to turn the ascent calculation into an unbounded loop.
        if (gravity <= 0.0) return launch * (1.0 - heightPenalty);
        double target = jumpHeight(launch, gravity, drag) * (1.0 - heightPenalty);
        double low = 0.0;
        double high = launch;
        for (int i = 0; i < 40; i++) {
            double middle = (low + high) / 2.0;
            if (jumpHeight(middle, gravity, drag) < target) low = middle;
            else high = middle;
        }
        return (low + high) / 2.0;
    }

    public static double jumpHeight(double launch, double gravity, double drag) {
        double height = 0.0;
        // The bound protects unusual custom attributes; ordinary player jumps finish in a few ticks.
        for (int i = 0; i < 4096 && launch > 0.0; i++) {
            height += launch;
            launch = (launch - gravity) * drag;
        }
        return height;
    }
}
