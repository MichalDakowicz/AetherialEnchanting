package aetherial.ritual;

/** Shared rune orbit for the physical carrier and its glyph trail; successful infusion consumes its silhouette. */
public final class RunePresentation {
    public record Orbit(double x, double y, double z, double scale) {}
    private RunePresentation() {}

    public static Orbit orbit(double elapsed, double endingElapsed, RitualTiming timing, boolean succeeded) {
        double rise = smooth(elapsed / 18);
        double radius = .45 + .55 * rise;
        double angle = elapsed * .045;
        double y = -.12 + rise * (.36 + Math.sin(elapsed * .07) * .12);
        if (endingElapsed >= 0) {
            double p = smooth(endingElapsed / (succeeded ? timing.infusionTicks() : timing.returnTicks()));
            if (succeeded) return new Orbit(Math.cos(angle) * radius * (1 - p), y * (1 - p),
                Math.sin(angle) * radius * (1 - p), 1 - p);
            radius = radius * (1 - p) + .45 * p;
            angle *= 1 - p;
            y = y * (1 - p) - .12 * p;
        }
        return new Orbit(Math.cos(angle) * radius, y, Math.sin(angle) * radius, 1);
    }

    private static double smooth(double progress) {
        double p = Math.clamp(progress, 0, 1);
        return p * p * (3 - 2 * p);
    }
}
