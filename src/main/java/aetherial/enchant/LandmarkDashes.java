package aetherial.enchant;

/**
 * Cuts Landmark's preview into dashes: the flight path along its length, and the marker cube along its twelve edges.
 *
 * <p><b>Why dashes at all.</b> In first person the predicted arc lies in a vertical plane that passes almost through
 * the eye — the shot leaves a tenth of a block under it, along the crosshair — and any curve in a plane through the
 * eye projects to a straight line on screen, however much it bends. A solid line therefore read as a straight line
 * out of the crosshair, which is what the user reported. Dashes of one length <i>in the world</i> bring back the
 * missing depth: near ones are long on screen, far ones short, and the gaps close up with distance, so the line reads
 * as receding and falling rather than as a flat stroke. That is why the lengths here are measured along the path in
 * blocks and never on screen: screen-constant dashes would carry no depth and look exactly as straight as before.
 *
 * <p><b>Game-free, like {@link LandmarkPath}</b>, so the one piece of geometry here that is ours — where each dash
 * begins and ends, and what happens where a dash crosses a tick boundary — is pinned by a unit test rather than
 * judged by eye in a client, which Claude does not have.
 *
 * <p><b>Streamed into a {@link Sink} rather than returned as a list.</b> The preview draws every frame, a path can run
 * to hundreds of ticks and so to hundreds of dashes, and the only thing done with a dash is to write its two
 * vertices at once. A returned list would allocate an object per dash, or an array to grow, just to be walked once
 * and dropped; the sink lets the renderer write straight into the vertex buffer and allocates nothing but itself.
 */
public final class LandmarkDashes {
    /** Receives one straight piece of a dash; a dash that bends round a corner of the path arrives as two. */
    @FunctionalInterface
    public interface Sink {
        void segment(double fromX, double fromY, double fromZ, double toX, double toY, double toZ);
    }

    private LandmarkDashes() {}

    /**
     * Hands {@code sink} the dashed form of {@code path}: dashes {@code dash} long with {@code gap} between them,
     * measured along the path's length.
     *
     * <p><b>The pattern starts with a dash at the path's first point</b> and runs on from there, dash {@code k}
     * covering {@code [k * (dash + gap), k * (dash + gap) + dash]} of the length travelled. Anchored at the start,
     * where the preview's line begins at a fixed distance from the shooter, so the near dashes stay where they are
     * while the player aims and only the far end of the pattern changes. Anchoring at the impact instead would have
     * guaranteed a dash touching the marker, but every twitch of the aim changes the path's length, and the whole
     * pattern would crawl along the line toward and away from the player's eye — the one place motion is noticed
     * most. Each dash's bounds come from its index rather than from adding up dash and gap lengths, so rounding does
     * not accumulate down a long path.
     *
     * <p><b>A dash that crosses a tick boundary bends with the path</b>: it is handed over as one piece per segment
     * it touches, the pieces meeting exactly at the path's point, so a dash on a steep descent follows the curve
     * instead of cutting across it. <b>A dash still running when the path ends is cut there</b>, and its last piece
     * ends exactly on the last point — the impact — rather than at a point interpolated a rounding error away from
     * it. A path that ends inside a gap simply ends with the dash before it, up to {@code gap} short of the last point.
     *
     * <p>No piece of no length along the path is handed over: a segment of the path with no length is passed over
     * without breaking the pattern, and a dash ending exactly on a point of the path contributes nothing to the next
     * segment. A dash ending a rounding error past a point can still leave a piece far too short to see, whose ends
     * may even round to one position once the renderer makes them camera-relative; the renderer keeps its own guard
     * for that, since a piece with no length has no direction to widen the line across.
     *
     * @param dash the length of each dash, in blocks; must be positive and finite
     * @param gap  the length of each gap, in blocks; must be finite and not negative (zero draws the path whole, cut
     *             into pieces)
     */
    public static void along(LandmarkPath path, double dash, double gap, Sink sink) {
        if (!(dash > 0.0) || !Double.isFinite(dash)) {
            throw new IllegalArgumentException("a dash must have a positive, finite length: " + dash);
        }
        if (!(gap >= 0.0) || !Double.isFinite(gap)) {
            throw new IllegalArgumentException("a gap must have a finite length and not a negative one: " + gap);
        }
        double period = dash + gap;
        long index = 0;
        double dashStart = 0.0;
        double dashEnd = dash;
        // The length travelled along the path to the start of the current segment. At the start of every segment the
        // current dash ends at or past this, because a dash is only left behind once it has been seen to end.
        double travelled = 0.0;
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
            double length = Math.sqrt(stepX * stepX + stepY * stepY + stepZ * stepZ);
            if (length == 0.0) {
                continue;
            }
            double segmentEnd = travelled + length;
            while (dashStart < segmentEnd) {
                double pieceStart = Math.max(dashStart, travelled);
                boolean runsOn = dashEnd >= segmentEnd;
                double pieceEnd = runsOn ? segmentEnd : dashEnd;
                if (pieceEnd > pieceStart) {
                    // A piece continuing a dash from the last segment starts at t = 0 exactly, so on the shared point.
                    // Its end is the segment's own end point when it runs on, for the same reason from the other side:
                    // from + 1.0 * step need not round back to the point it came from.
                    double startT = (pieceStart - travelled) / length;
                    double endT = (pieceEnd - travelled) / length;
                    sink.segment(fromX + startT * stepX, fromY + startT * stepY, fromZ + startT * stepZ,
                        runsOn ? toX : fromX + endT * stepX,
                        runsOn ? toY : fromY + endT * stepY,
                        runsOn ? toZ : fromZ + endT * stepZ);
                }
                if (runsOn) {
                    break;
                }
                index++;
                dashStart = index * period;
                dashEnd = dashStart + dash;
            }
            travelled = segmentEnd;
        }
    }

    /**
     * Hands {@code sink} the twelve edges of a cube centred on the origin, {@code 2 * half} to a side, each drawn as
     * {@code dashesPerEdge} equal dashes with equal gaps between them.
     *
     * <p><b>Counted per edge rather than measured like the path</b>, because what makes a dashed box read as a box is
     * its corners: every edge starts and ends on a dash, so each corner is three dashes meeting and stays solid. Run
     * through {@link #along} with a dash and gap of their own, an edge would keep its corners only when dash and gap
     * happened to divide it exactly, and the path's own half-block dash on a half-block edge would draw it whole — no
     * dashes at all. Dividing each edge into {@code 2 * dashesPerEdge - 1} equal parts and drawing every other one
     * keeps the corners by construction, whatever the size.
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
