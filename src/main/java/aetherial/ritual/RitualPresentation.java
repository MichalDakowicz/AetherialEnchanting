package aetherial.ritual;

/** One game-free pose clock keeps the rendered item and its particle origin together. */
public final class RitualPresentation {
    public static final double REST_HEIGHT = 1.18;
    public static final double LIFT = 1.05;
    public static final int INFUSION_TICKS = 18;
    public static final int SEAL_TICKS = 6;
    public static final int RETURN_TICKS = 32;
    public static final int ENDING_TICKS = INFUSION_TICKS + SEAL_TICKS + RETURN_TICKS;
    private static final int SPIN_DOWN_TICKS = 12;

    public record Pose(double height, double rotationOffset) {}

    private RitualPresentation() {}

    public static double workLift(double elapsed, int duration, double initialLift) {
        double rise = smooth(elapsed / Math.min(18, Math.max(1, duration * .35)));
        return initialLift + (1 - initialLift) * rise;
    }

    public static double workSpin(double elapsed, int duration) {
        double ticks = Math.clamp(elapsed, 0, duration);
        return duration <= 0 ? 0 : .03 * ticks * ticks / duration;
    }

    public static double endingSpin(double elapsed, double workedElapsed, int duration) {
        double velocity = duration <= 0 ? 0 : .06 * Math.clamp(workedElapsed / duration, 0, 1);
        double p = Math.clamp(elapsed / SPIN_DOWN_TICKS, 0, 1);
        // Integrating the falling rate prevents the angle reset that used to accompany the last tick.
        return velocity * SPIN_DOWN_TICKS * (p - p * p / 2);
    }

    public static double endingLift(double elapsed, double workedElapsed, int duration, double initialLift,
                                    boolean succeeded) {
        double hold = succeeded ? INFUSION_TICKS + SEAL_TICKS : 0;
        return workLift(workedElapsed, duration, initialLift) * (1 - smooth((elapsed - hold) / RETURN_TICKS));
    }

    public static Pose idle(double now, double rotationOffset) {
        return pose(now, 0, rotationOffset);
    }

    public static Pose work(double now, double elapsed, int duration, double initialLift, double rotationOffset) {
        return pose(now, workLift(elapsed, duration, initialLift), rotationOffset + workSpin(elapsed, duration));
    }

    public static Pose ending(double now, double elapsed, double workedElapsed, int duration, double initialLift,
                              boolean succeeded, double rotationOffset) {
        return pose(now, endingLift(elapsed, workedElapsed, duration, initialLift, succeeded),
            rotationOffset + endingSpin(elapsed, workedElapsed, duration));
    }

    private static Pose pose(double now, double lift, double rotationOffset) {
        double bob = Math.sin(now * .08) * (.045 - .02 * lift);
        return new Pose(REST_HEIGHT + LIFT * lift + bob, rotationOffset);
    }

    private static double smooth(double p) {
        double t = Math.clamp(p, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
