package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LandmarkPathTest {
    private static final double EXACT = 1.0E-12;

    @Test
    void theFirstSegmentIsClippedAtTheDistanceRatherThanDropped() {
        // A full-draw arrow's first tick: three blocks, so the two-block start lies inside it.
        LandmarkPath path = path(0, 0, 0, 3, 0, 0, 6, -1, 0);
        LandmarkPath line = trimmed(path);
        assertEquals(3, line.size());
        assertPoint(line, 0, 2, 0, 0);
        assertPoint(line, 1, 3, 0, 0);
        assertPoint(line, 2, 6, -1, 0);
    }

    @Test
    void theClipPointIsTheDistanceFromTheLaunchInAStraightLineOnTheSegmentThatCrosses() {
        // The second point is 1.22 blocks out, the third 5.9: the crossing is on the second segment, slanted in all
        // three axes, which is where an arithmetic slip in the quadratic would show.
        LandmarkPath path = path(10, 64, 10, 10.5, 64.5, 11, 13, 65, 15);
        LandmarkPath line = trimmed(path);
        assertEquals(2, line.size());
        double dx = line.x(0) - 10;
        double dy = line.y(0) - 64;
        double dz = line.z(0) - 10;
        assertEquals(2.0, Math.sqrt(dx * dx + dy * dy + dz * dz), EXACT);
        double along = (line.x(0) - 10.5) / 2.5;
        assertTrue(along > 0.0 && along < 1.0, "the start is not inside the segment that crosses: " + along);
        assertEquals(64.5 + along * 0.5, line.y(0), EXACT);
        assertEquals(11 + along * 4, line.z(0), EXACT);
        assertPoint(line, 1, 13, 65, 15);
    }

    @Test
    void aWeakDrawDropsTheShortTicksInsideAndClipsTheOneThatCrosses() {
        // Half a block a tick: the first four points stay inside two blocks, the fifth leaves it.
        LandmarkPath path = path(0, 0, 0, 0.5, 0, 0, 1.0, 0, 0, 1.5, 0, 0, 2.5, 0, 0, 3.0, 0, 0);
        LandmarkPath line = trimmed(path);
        assertEquals(3, line.size());
        assertPoint(line, 0, 2.0, 0, 0);
        assertPoint(line, 1, 2.5, 0, 0);
        assertPoint(line, 2, 3.0, 0, 0);
    }

    @Test
    void aCrossingExactlyOnAPointIsNotWrittenTwice() {
        LandmarkPath path = path(0, 0, 0, 2, 0, 0, 5, 0, 0);
        LandmarkPath line = trimmed(path);
        assertEquals(2, line.size());
        assertPoint(line, 0, 2, 0, 0);
        assertPoint(line, 1, 5, 0, 0);
    }

    @Test
    void aShotStrikingWithinTheDistanceLeavesNoLine() {
        assertNull(path(0, 0, 0, 0.5, 0, 0, 1.2, -0.3, 0).beyond(2.0));
        // Striking exactly at the distance leaves a single point, which is no line either.
        assertNull(path(0, 0, 0, 1, 0, 0, 2, 0, 0).beyond(2.0));
        assertNull(path(0, 0, 0).beyond(2.0));
        assertNull(new LandmarkPath().beyond(2.0));
    }

    @Test
    void onlyTheStartIsTrimmedSoAFlightFallingBackPastItsArcherKeepsItsDescent() {
        // Straight up and back down past the launch point: the return passes inside two blocks and is kept.
        LandmarkPath path = path(0, 0, 0, 0, 3, 0, 0, 4, 0, 0, 1, 0, 0, -3, 0);
        LandmarkPath line = trimmed(path);
        assertEquals(5, line.size());
        assertPoint(line, 0, 0, 2, 0);
        assertPoint(line, 3, 0, 1, 0);
        assertPoint(line, 4, 0, -3, 0);
    }

    @Test
    void aLongFlightGrowsPastItsInitialRoomWithoutLosingAPoint() {
        LandmarkPath path = new LandmarkPath();
        for (int tick = 0; tick <= LandmarkBallistics.MAX_TICKS; tick++) {
            path.add(tick, -0.5 * tick, 2 * tick);
        }
        assertEquals(LandmarkBallistics.MAX_TICKS + 1, path.size());
        for (int tick = 0; tick <= LandmarkBallistics.MAX_TICKS; tick++) {
            assertPoint(path, tick, tick, -0.5 * tick, 2 * tick);
        }
        assertThrows(IndexOutOfBoundsException.class, () -> path.x(LandmarkBallistics.MAX_TICKS + 1));
    }

    @Test
    void theDistanceMustBePositive() {
        LandmarkPath path = path(0, 0, 0, 3, 0, 0);
        assertThrows(IllegalArgumentException.class, () -> path.beyond(0.0));
        assertThrows(IllegalArgumentException.class, () -> path.beyond(Double.NaN));
    }

    /** The path past the preview's two blocks, which the case expects there to be. */
    private static LandmarkPath trimmed(LandmarkPath path) {
        LandmarkPath line = path.beyond(2.0);
        assertNotNull(line, "the path was expected to reach past two blocks");
        return line;
    }

    private static LandmarkPath path(double... coordinates) {
        LandmarkPath path = new LandmarkPath();
        for (int i = 0; i < coordinates.length; i += 3) {
            path.add(coordinates[i], coordinates[i + 1], coordinates[i + 2]);
        }
        return path;
    }

    private static void assertPoint(LandmarkPath path, int index, double x, double y, double z) {
        assertEquals(x, path.x(index), EXACT, "x of point " + index);
        assertEquals(y, path.y(index), EXACT, "y of point " + index);
        assertEquals(z, path.z(index), EXACT, "z of point " + index);
    }
}
