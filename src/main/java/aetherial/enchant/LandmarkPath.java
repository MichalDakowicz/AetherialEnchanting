package aetherial.enchant;

import java.util.Arrays;
import java.util.Objects;

/**
 * Landmark's predicted flight as a polyline: the point the shot leaves from, where it stands at the end of every
 * tick it flies clear, and last the point it strikes. {@link LandmarkPrediction} records it while it flies, the
 * gametests hold it tick by tick against a real projectile, and the preview moves its start to the weapon and draws
 * it as a line.
 *
 * <p><b>Game-free, like {@link LandmarkBallistics}</b>, so that bending its start for the preview — the one piece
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
        this.coordinates = new double[3 * INITIAL_POINTS];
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
     * Moves this path's first point to {@code (x, y, z)} and eases the move out along the rest, so that point
     * {@code i} of {@code n} moves by {@code (n - 1 - i) / (n - 1)} of it and the last point does not move at all.
     * In place: the preview owns the path it is handed, fresh from this frame's prediction, and only draws it.
     *
     * <p><b>Why a drawn path is bent at all.</b> The shot really leaves from a tenth of a block under the eye,
     * straight along the crosshair. In first person a line drawn from there comes out of the middle of the screen
     * rather than out of the weapon, and it lies in a vertical plane through the eye, so it projects to a straight
     * line however much it falls. The preview moves the start to where the bow or crossbow is drawn and lets the
     * offset die away down the flight, as ProjectilesTrajectoryPreview does: the line leaves the weapon; where the
     * weapon is held off to one side, as a drawn bow is, the drawn arc no longer lies in a plane through the eye, so
     * its fall shows on screen; and it still ends on the impact the marker sits on, because the last point is exactly
     * where it was.
     *
     * <p><b>Eased by point, not by length.</b> The points are the ticks of the flight, so the offset falls by the
     * same share each tick, which is PTP's rule too; weighting by length flown would need a pass to measure the path
     * first and would only move where along a fraction of a block the merge happens. The first point is set to the
     * given one exactly rather than moved by the full offset, which could land a rounding error away from it.
     *
     * <p>A path of one point, or none, has nothing to ease along and is left alone; a prediction always yields at
     * least the launch point and the impact.
     */
    public void startFrom(double x, double y, double z) {
        if (this.size < 2) {
            return;
        }
        double offsetX = x - this.coordinates[0];
        double offsetY = y - this.coordinates[1];
        double offsetZ = z - this.coordinates[2];
        this.coordinates[0] = x;
        this.coordinates[1] = y;
        this.coordinates[2] = z;
        int last = this.size - 1;
        for (int i = 1; i < last; i++) {
            double weight = (double)(last - i) / last;
            this.coordinates[3 * i] += weight * offsetX;
            this.coordinates[3 * i + 1] += weight * offsetY;
            this.coordinates[3 * i + 2] += weight * offsetZ;
        }
    }
}
