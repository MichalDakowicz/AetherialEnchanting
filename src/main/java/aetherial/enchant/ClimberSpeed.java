package aetherial.enchant;

/** The vertical travel factor for the two Climber levels. */
public final class ClimberSpeed {
    private ClimberSpeed() {}

    public static double multiplier(int level) {
        return switch (level) {
            case 1 -> 1.5;
            case 2 -> 2.0;
            default -> 1.0;
        };
    }
}
