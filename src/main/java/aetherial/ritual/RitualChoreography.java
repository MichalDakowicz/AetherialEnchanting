package aetherial.ritual;

import java.util.ArrayList;
import java.util.List;

/** Bounded, deterministic traces; no world reads, payments or randomly chosen outcomes. */
public final class RitualChoreography {
    public record Point(double x, double y, double z) {}

    private RitualChoreography() {}

    public static List<Point> frame(RitualScene scene, double progress, long elapsed) {
        double p = Math.clamp(progress, 0, 1);
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            double t = i / 11.0;
            points.add(switch (scene) {
                case GLYPH_LOOM -> new Point(Math.cos(a + elapsed * .07) * (.8 - p * .4),
                    -.3 + t * .6, Math.sin(a + elapsed * .07) * (.8 - p * .4));
                case LIVING_FOLIO -> new Point(Math.sin(t * Math.PI) * .65,
                    -.3 + t * .6, -.5 + p * .8);
                case UNBINDING_THREAD -> new Point((t - .5) * .5,
                    Math.sin(t * Math.PI * 2 + elapsed * .1) * .1, .2 + p * .75);
                case BORROWED_CROWN -> new Point(Math.cos(a) * (.65 - p * .25),
                    .25 + Math.sin(a * 3 + elapsed * .15) * .1 + (1 - p) * .25,
                    Math.sin(a) * (.65 - p * .25));
                case CROWN_SUNDERING -> new Point(Math.cos(a) * (.4 + p * .5),
                    .2 + p * .3, Math.sin(a) * (.4 + p * .5));
                case WARDED_SEVERANCE -> new Point((i % 4 < 2 ? -.65 : .65),
                    -.4 + t, (i % 2 == 0 ? -.65 : .65));
                case STITCHWORK -> new Point((t - .5) * .8,
                    (Math.floor(p * 5) - 2) * .1, Math.sin(t * Math.PI * 4) * .12);
                case SEALED_CONSTELLATION -> new Point(Math.cos(a) * (.75 - p * .3),
                    Math.sin(a) * (.55 - p * .2), -.45);
            });
        }
        return List.copyOf(points);
    }

    /** A bowed trace changes direction for extraction without requiring a rigid room arrangement. */
    public static Point strand(Point source, Point target, double fraction, boolean outward, int lane) {
        double t = Math.clamp(outward ? 1 - fraction : fraction, 0, 1);
        double bow = Math.sin(t * Math.PI);
        return new Point(source.x + (target.x - source.x) * t + bow * Math.sin(lane * 2.4) * .25,
            source.y + (target.y - source.y) * t + bow * .35,
            source.z + (target.z - source.z) * t + bow * Math.cos(lane * 2.4) * .25);
    }
}
