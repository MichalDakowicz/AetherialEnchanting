package aetherial.enchant;

/** The chosen 2×/3×/4× curve over vanilla's reel impulse. */
public final class WranglerPull {
    public static final int MAX_LEVEL = 3;

    private WranglerPull() {}

    public static double multiplier(int level) {
        return 1.0 + Math.clamp(level, 0, MAX_LEVEL);
    }
}
