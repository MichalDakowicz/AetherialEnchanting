package aetherial.enchant;

import java.util.Arrays;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

/**
 * Landmark's predicted flight as a polyline: the point the shot leaves from, where it stands at the end of every
 * tick it flies clear, and last the point it strikes. {@link LandmarkPrediction} records it while it flies, the
 * gametests hold it tick by tick against a real projectile, and the preview draws the part of it past the shooter
 * as a line.
 *
 * <p><b>Game-free, like {@link LandmarkBallistics}</b>, so that trimming its start for the preview — the one piece
 * of geometry here that is ours rather than the game's — is pinned by a unit test instead of by eye in a client.
 *
 * <p><b>Flat doubles rather than a list of {@code Vec3}.</b> A path is predicted afresh every frame and can run to
 * the prediction's 1200-tick cost guard; one array that doubles when it fills costs a handful of allocations per
 * frame where a point object per tick would cost one per tick, each thrown away a frame later. Doubles, not floats,
 * because these are world coordinates and the gametests compare them against a real projectile's to the last bit;
 * the preview narrows to floats only after making them camera-relative.
 */
public final class LandmarkPath {
    /**
     * Room for a typical shot without growing: a full-draw arrow lands anywhere from a few ticks to about forty on
     * level ground. Longer flights (lobs, slow draws, a fall into a ravine) double it as often as they need.
     */
    private static final int INITIAL_POINTS = 48;

    private double[] coordinates;
    private int size;

    public LandmarkPath() {
        this(INITIAL_POINTS);
    }

    private LandmarkPath(int capacity) {
        this.coordinates = new double[3 * Math.max(1, capacity)];
    }

    public void add(double x, double y, double z) {
        if (3 * this.size == this.coordinates.length) {
            this.coordinates = Arrays.copyOf(this.coordinates, 2 * this.coordinates.length);
        }
        this.coordinates[3 * this.size] = x;
        this.coordinates[3 * this.size + 1] = y;
        this.coordinates[3 * this.size + 2] = z;
        this.size++;
    }

    public int size() {
        return this.size;
    }

    public double x(int index) {
        return this.coordinates[3 * Objects.checkIndex(index, this.size)];
    }

    public double y(int index) {
        return this.coordinates[3 * Objects.checkIndex(index, this.size) + 1];
    }

    public double z(int index) {
        return this.coordinates[3 * Objects.checkIndex(index, this.size) + 2];
    }

    /**
     * The part of this path that lies past {@code distance} from its first point, as a new path, or {@code null}
     * when the path never gets that far or nothing drawable is left.
     *
     * <p>The new path begins exactly where this one first reaches {@code distance} — part-way along whichever
     * segment crosses it, not at that segment's far end. The segment is <b>clipped rather than dropped whole</b>
     * because a full-power arrow's first tick is three blocks long: dropping it would start the line a whole tick
     * out, and a weak draw's first tick is a tenth of that, so the line's start would jump about with the draw
     * instead of sitting at one steady distance from the shooter.
     *
     * <p><b>Straight-line distance from the first point, and only the first crossing.</b> Straight-line because the
     * reason for trimming is how close the line comes to the shooter's eye, which is what the chord measures and the
     * length flown does not; a weak lob curls down enough in its first two blocks for the two to differ. Only the
     * first crossing because this trims the start and nothing else: a shot that later falls back within
     * {@code distance} — a lob straight up, coming down past its archer — keeps every point after the crossing, since
     * that stretch is path the player needs to see.
     *
     * @param distance how far from the first point the returned path begins; must be positive, so that the point
     *                 before the crossing is strictly inside it and the crossing segment has a length to clip
     */
    public @Nullable LandmarkPath beyond(double distance) {
        if (!(distance > 0.0)) {
            throw new IllegalArgumentException("the trimmed distance must be positive: " + distance);
        }
        if (this.size < 2) {
            return null;
        }
        double originX = this.coordinates[0];
        double originY = this.coordinates[1];
        double originZ = this.coordinates[2];
        double limit = distance * distance;
        for (int i = 1; i < this.size; i++) {
            double outX = this.coordinates[3 * i] - originX;
            double outY = this.coordinates[3 * i + 1] - originY;
            double outZ = this.coordinates[3 * i + 2] - originZ;
            if (outX * outX + outY * outY + outZ * outZ < limit) {
                continue;
            }
            // Point i is the first at or past the distance, so point i - 1 is strictly inside it. The crossing is
            // the one root in (0, 1] of |in + t * step|^2 = distance^2, with in the inside point taken from the
            // origin: the constant term is negative because that point is inside, so the roots straddle zero and
            // the positive one is the crossing.
            double fromX = this.coordinates[3 * (i - 1)];
            double fromY = this.coordinates[3 * (i - 1) + 1];
            double fromZ = this.coordinates[3 * (i - 1) + 2];
            double stepX = this.coordinates[3 * i] - fromX;
            double stepY = this.coordinates[3 * i + 1] - fromY;
            double stepZ = this.coordinates[3 * i + 2] - fromZ;
            double inX = fromX - originX;
            double inY = fromY - originY;
            double inZ = fromZ - originZ;
            double a = stepX * stepX + stepY * stepY + stepZ * stepZ;
            double b = inX * stepX + inY * stepY + inZ * stepZ;
            double c = inX * inX + inY * inY + inZ * inZ - limit;
            // Clamped because rounding can put a crossing that falls exactly on point i a hair past the segment.
            double t = Math.min(1.0, (-b + Math.sqrt(b * b - a * c)) / a);

            LandmarkPath trimmed = new LandmarkPath(this.size - i + 1);
            trimmed.add(fromX + t * stepX, fromY + t * stepY, fromZ + t * stepZ);
            // A crossing exactly on point i would otherwise be written twice, and a segment of no length has no
            // direction to draw a line along.
            for (int j = t < 1.0 ? i : i + 1; j < this.size; j++) {
                trimmed.add(this.coordinates[3 * j], this.coordinates[3 * j + 1], this.coordinates[3 * j + 2]);
            }
            return trimmed.size >= 2 ? trimmed : null;
        }
        return null;
    }
}
