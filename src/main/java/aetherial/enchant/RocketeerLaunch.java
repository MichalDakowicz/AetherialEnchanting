package aetherial.enchant;

/** Invert vanilla's discrete ascent rather than treating two blocks as a velocity or a teleport. */
public final class RocketeerLaunch {
    public static final double HEIGHT = 2;
    private RocketeerLaunch() {}

    public static double velocity(double gravity, double drag) {
        if (gravity <= 0) return 0.5;
        double low = 0;
        double high = Math.max(HEIGHT, gravity * HEIGHT);
        for (int i = 0; i < 40; i++) {
            double middle = (low + high) / 2;
            if (BurdenWeight.jumpHeight(middle, gravity, drag) < HEIGHT) low = middle;
            else high = middle;
        }
        return (low + high) / 2;
    }
}
