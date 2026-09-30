package aetherial.enchant;

/**
 * Cuts Landmark's preview into dashes: the flight path tick by tick, and the marker cube along its twelve edges.
 *
 * <p><b>Why dashes at all.</b> In first person the predicted arc lies in a vertical plane that passes almost through
 * the eye — the shot leaves a tenth of a block under it, along the crosshair — and any curve in a plane through the
 * eye projects to a straight line on screen, however much it bends. A solid line therefore read as a straight line
 * out of the crosshair, which is what the user reported. Dashes that are stretches of the flight rather than of the
 * screen bring back the missing depth: near ones are long on screen, far ones short, and the gaps close up with
 * distance, so the line reads as receding and falling rather than as a flat stroke.
 *
 * <p><b>Game-free, like {@link LandmarkPath}</b>, so the one piece of geometry here that is ours — where each dash
 * begins and ends — is pinned by a unit test rather than judged by eye in a client, which Claude does not have.
 *
 * <p><b>Streamed into a {@link Sink} rather than returned as a list.</b> The preview draws every frame, a path can run
 * to hundreds of ticks and so to hundreds of dashes, and the only thing done with a dash is to write its two
 * vertices at once. A returned list would allocate an object per dash, or an array to grow, just to be walked once
 * and dropped; the sink lets the renderer write straight into the vertex buffer and allocates nothing but itself.
 */
public final class LandmarkDashes {
    /** Receives one straight dash of the path, or one straight dash of a cube's edge. */
    @FunctionalInterface
    public interface Sink {
        void segment(double fromX, double fromY, double fromZ, double toX, double toY, double toZ);
    }

    private LandmarkDashes() {}

    /**
     * Hands {@code sink} the dashes of {@code path} as seen from {@code (eyeX, eyeY, eyeZ)}: dash and gap are
     * measured in the angle the path sweeps across the viewer's sight, so on screen every dash is about as long as
     * every other, and every gap too, near or far.
     *
     * <p><b>Why by angle, after three patterns measured in the world.</b> Dashes of a fixed length along the path, 0.5
     * on and 0.3 off and then 0.5 on and 1.5 off, read in a live client as a solid dotted line; ProjectilesTrajectory
     * Preview's half of every tick, which the user pointed at next (2026-09-30), still left "larger gaps needed" in
     * the next screenshot: the far, falling end of a shot was a string of specks, and the first tick, leaving the
     * weapon, one long stroke across the screen. All three shared the fault. A length in the world shrinks on screen
     * with distance, and shrinks again where the path runs away from the eye, which a shot does for most of its
     * flight, so any world-sized gap is open near the weapon and closed a little farther on. Measured by the angle it
     * spans at the eye, a dash's size on screen is fixed, whatever its distance or slant: equal angles are equal
     * lengths on screen to within the lens's distortion, which is small away from the edges. The user had asked for
     * this before ("make it from player based") when a pattern sized that way was half built.
     *
     * <p>The alternative that lost was scaling a world length by the distance from the eye. It fixes distance but not
     * slant, and slant is most of the problem here: a shot falling away from the viewer is foreshortened long before
     * it is far.
     *
     * <p><b>The pattern starts with a dash where the line starts</b> and runs on across tick boundaries, so a dash may
     * span several ticks and bends with the path as pieces that meet exactly on its points. It shifts along the line as
     * the aim moves, which is what any pattern fixed to the screen does. The last dash is cut exactly on the path's end,
     * which is the impact the marker sits on.
     *
     * <p><b>Where along a segment an angle is reached</b> is found in closed form, not by moving a straight fraction
     * of the segment: seen from a point, a straight segment's angle does not grow in step with its length. In the
     * triangle of the eye, the segment's start and the point sought, the law of sines puts the point at
     * {@code |a| sin(phi) / sin(phi + alpha)} along the segment, where {@code a} runs from the eye to the start,
     * {@code phi} is the angle sought and {@code alpha} is the angle at the start between the eye and the segment.
     *
     * <p>A segment of no length, one with an end at the eye, or one running straight through the eye has no angle to
     * measure, so it is passed over, and the pattern carries on from the next segment. None occurs in play: the line
     * starts at the weapon, a hand's breadth from the eye.
     *
     * @param dash the angle each dash spans, in radians; positive and finite
     * @param gap  the angle each gap spans, in radians; positive and finite
     */
    public static void byViewAngle(LandmarkPath path, double eyeX, double eyeY, double eyeZ, double dash, double gap,
                                   Sink sink) {
        if (!(dash > 0.0) || !Double.isFinite(dash) || !(gap > 0.0) || !Double.isFinite(gap)) {
            throw new IllegalArgumentException("dash and gap must be positive angles: " + dash + ", " + gap);
        }
        double period = dash + gap;
        // The angle swept from the line's start to the current segment's start. Dash n covers [n * period, n * period
        // + dash] of it, found from its index rather than by stepping a phase, so no rounding builds up along a long
        // path and no sliver of a period left over by rounding can stall the walk.
        double total = 0.0;
        for (int i = 1; i < path.size(); i++) {
            double fromX = path.x(i - 1);
            double fromY = path.y(i - 1);
            double fromZ = path.z(i - 1);
            double toX = path.x(i);
            double toY = path.y(i);
            double toZ = path.z(i);
            double stepX = toX - fromX;
            double stepY = toY - fromY;
            double stepZ = toZ - fromZ;
            double step = Math.sqrt(stepX * stepX + stepY * stepY + stepZ * stepZ);
            double aX = fromX - eyeX;
            double aY = fromY - eyeY;
            double aZ = fromZ - eyeZ;
            double bX = toX - eyeX;
            double bY = toY - eyeY;
            double bZ = toZ - eyeZ;
            double a = Math.sqrt(aX * aX + aY * aY + aZ * aZ);
            double b = Math.sqrt(bX * bX + bY * bY + bZ * bZ);
            double crossX = aY * bZ - aZ * bY;
            double crossY = aZ * bX - aX * bZ;
            double crossZ = aX * bY - aY * bX;
            double cross = Math.sqrt(crossX * crossX + crossY * crossY + crossZ * crossZ);
            double sweep = Math.atan2(cross, aX * bX + aY * bY + aZ * bZ);
            if (step == 0.0 || a == 0.0 || b == 0.0 || cross <= 1.0E-12 * a * b) {
                continue;
            }
            // The angle at the segment's start between the way back to the eye and the way along the segment.
            double alpha = Math.acos(Math.clamp(-(aX * stepX + aY * stepY + aZ * stepZ) / (a * step), -1.0, 1.0));
            double end = total + sweep;
            for (long n = (long)Math.floor(total / period); n * period < end; n++) {
                double on = Math.max(total, n * period);
                double off = Math.min(end, n * period + dash);
                if (off <= on) {
                    continue;
                }
                double startT = Math.clamp(along(a, alpha, on - total) / step, 0.0, 1.0);
                // A dash that runs to the segment's end stops on the point itself, so dashes bending round a tick
                // meet exactly and the last one ends exactly on the impact.
                if (off >= end) {
                    sink.segment(fromX + startT * stepX, fromY + startT * stepY, fromZ + startT * stepZ, toX, toY, toZ);
                } else {
                    double endT = Math.clamp(along(a, alpha, off - total) / step, 0.0, 1.0);
                    sink.segment(fromX + startT * stepX, fromY + startT * stepY, fromZ + startT * stepZ,
                        fromX + endT * stepX, fromY + endT * stepY, fromZ + endT * stepZ);
                }
            }
            total = end;
        }
    }

    /**
     * How far along a segment, in blocks, the point lies that the eye sees {@code phi} radians from the segment's
     * start, by the law of sines; {@code a} is the eye's distance from the start and {@code alpha} the angle at the
     * start between the eye and the segment.
     */
    private static double along(double a, double alpha, double phi) {
        return phi == 0.0 ? 0.0 : a * Math.sin(phi) / Math.sin(phi + alpha);
    }

    /**
     * Hands {@code sink} the twelve edges of a cube centred on the origin, {@code 2 * half} to a side, each drawn as
     * {@code dashesPerEdge} equal dashes with equal gaps between them.
     *
     * <p><b>Counted per edge</b>, because what makes a dashed box read as a box is its corners: every edge starts and
     * ends on a dash, so each corner is three dashes meeting and stays solid. Cut with a dash and gap of fixed length,
     * as the path once was, an edge would keep its corners only when dash and gap happened to divide it exactly, and
     * the path's old half-block dash on a half-block edge would have drawn it whole — no dashes at all. Dividing each
     * edge into {@code 2 * dashesPerEdge - 1} equal parts and drawing every other one keeps the corners by
     * construction, whatever the size.
     *
     * @param half          half the cube's side, in blocks; must be positive and finite
     * @param dashesPerEdge how many dashes each edge is drawn as; must be at least one (one draws the edges whole)
     */
    public static void cubeEdges(double half, int dashesPerEdge, Sink sink) {
        if (!(half > 0.0) || !Double.isFinite(half)) {
            throw new IllegalArgumentException("a cube must have a positive, finite size: " + half);
        }
        if (dashesPerEdge < 1) {
            throw new IllegalArgumentException("an edge needs at least one dash: " + dashesPerEdge);
        }
        double part = 2.0 * half / (2 * dashesPerEdge - 1);
        for (int axis = 0; axis < 3; axis++) {
            for (int corner = 0; corner < 4; corner++) {
                // The edge runs along this axis; the other two axes, in order, are fixed at one face or the other.
                double u = (corner & 1) == 0 ? -half : half;
                double v = (corner & 2) == 0 ? -half : half;
                for (int j = 0; j < dashesPerEdge; j++) {
                    // The outermost ends are the corners themselves, so no rounding in the parts can open a corner.
                    double from = j == 0 ? -half : -half + 2 * j * part;
                    double to = j == dashesPerEdge - 1 ? half : -half + (2 * j + 1) * part;
                    switch (axis) {
                        case 0 -> sink.segment(from, u, v, to, u, v);
                        case 1 -> sink.segment(u, from, v, u, to, v);
                        default -> sink.segment(u, v, from, u, v, to);
                    }
                }
            }
        }
    }
}
