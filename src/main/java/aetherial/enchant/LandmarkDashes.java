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
     * Hands {@code sink} the first half of every segment of {@code path}: one dash per tick of the flight, from where
     * the tick starts to halfway to where it ends, with the other half left as the gap after it.
     *
     * <p><b>A dash per tick, the way ProjectilesTrajectoryPreview draws its dashed style</b>, which the user pointed
     * at (2026-09-30) after two rounds of dashes cut to a fixed length in blocks along the path. Those were 0.5 on and
     * 0.3 off, then 0.5 on and 1.5 off, and both read in a live client as nearly solid, like a dotted line: distance
     * and the path's recession from the eye narrow every gap on screen, so a gap of a fixed length that is open a few
     * blocks out has closed a little farther on. Half a tick is as long as the shot is fast — about a block and a half
     * at full draw, a tenth of that for the weakest — so the pattern is open where the shot is quick and tightens
     * where it slows and falls, which is the stretch of the arc a player reads as its curve. It cannot crawl along the
     * line either, which the fixed-length pattern had to be anchored at one end to avoid: each dash stands on its own
     * tick and moves only as the aim moves that tick.
     *
     * <p><b>Every segment, the last one included</b>: the flight's final, partial tick into the impact is dashed like
     * any other, so the line stops half that tick short of the marker, which reads as one more gap before it. Each
     * dash is straight within its own segment, so a dash never has to bend round a tick boundary, as the arc-length
     * dashes did.
     *
     * <p>A segment of no length is passed over — it has no half to draw, and the renderer could not give a line of no
     * length a direction to widen across. So is a path of fewer than two points, which has no segment at all.
     */
    public static void tickHalves(LandmarkPath path, Sink sink) {
        for (int i = 1; i < path.size(); i++) {
            double fromX = path.x(i - 1);
            double fromY = path.y(i - 1);
            double fromZ = path.z(i - 1);
            double stepX = path.x(i) - fromX;
            double stepY = path.y(i) - fromY;
            double stepZ = path.z(i) - fromZ;
            if (stepX == 0.0 && stepY == 0.0 && stepZ == 0.0) {
                continue;
            }
            sink.segment(fromX, fromY, fromZ, fromX + 0.5 * stepX, fromY + 0.5 * stepY, fromZ + 0.5 * stepZ);
        }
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
