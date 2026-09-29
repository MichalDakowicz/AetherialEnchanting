package aetherial.enchant;

/** The gaze-directed vertical travel for the two Climber levels. */
public final class ClimberSpeed {
    private static final double NORMAL_ASCENT = 0.2;
    private static final double NORMAL_DESCENT = 0.15;

    private ClimberSpeed() {}

    public static double multiplier(int level) {
        return switch (level) {
            case 1 -> 1.5;
            case 2 -> 2.0;
            default -> 1.0;
        };
    }

    public static double verticalMove(float pitch, int level, double vanillaMove, boolean suppressSliding) {
        double factor = multiplier(level);
        if (factor == 1.0) {
            return vanillaMove;
        }
        if (pitch <= -30.0F) {
            return NORMAL_ASCENT * factor;
        }
        if (pitch >= 30.0F) {
            return suppressSliding ? 0.0 : -NORMAL_DESCENT * factor;
        }
        return vanillaMove;
    }
}
