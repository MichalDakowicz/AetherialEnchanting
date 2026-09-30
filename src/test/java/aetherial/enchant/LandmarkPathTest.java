package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LandmarkPathTest {
    private static final double EXACT = 1.0E-12;

    @Test
    void theStartMovesToTheWeaponAndTheImpactStaysExactlyWhereItWas() {
        // World coordinates with no short binary form, so an impact moved "by zero" through arithmetic would show.
        LandmarkPath path = path(577.98, 99.96, -1.97, 580.84, 99.57, -1.11, 582.79, 99.45, 0.1, 584.66, 98.72, 1.02);
        path.startFrom(578.13, 99.81, -1.83);
        assertEquals(578.13, path.x(0));
        assertEquals(99.81, path.y(0));
        assertEquals(-1.83, path.z(0));
        // Exactly, not to within rounding: the marker is drawn on the impact and the line has to end inside it.
        assertEquals(584.66, path.x(3));
        assertEquals(98.72, path.y(3));
        assertEquals(1.02, path.z(3));
    }

    @Test
    void theOffsetEasesOutByTheSameShareEveryTick() {
        // Four points, so the two in between keep two thirds and one third of the offset.
        LandmarkPath path = path(0, 0, 0, 3, 0, 0, 6, -1, 0, 9, -3, 0);
        path.startFrom(0.3, -0.6, 0.9);
        assertPoint(path, 0, 0.3, -0.6, 0.9);
        assertPoint(path, 1, 3 + 0.2, -0.4, 0.6);
        assertPoint(path, 2, 6 + 0.1, -1 - 0.2, 0.3);
        assertPoint(path, 3, 9, -3, 0);
    }

    @Test
    void aLaunchPointAndAnImpactAloneMoveOnlyTheLaunchPoint() {
        LandmarkPath path = path(1, 2, 3, 4, 5, 6);
        path.startFrom(1.2, 1.9, 3.1);
        assertPoint(path, 0, 1.2, 1.9, 3.1);
        assertPoint(path, 1, 4, 5, 6);
    }

    @Test
    void aPathWithNoSegmentIsLeftAlone() {
        LandmarkPath single = path(4, 5, 6);
        single.startFrom(0, 0, 0);
        assertPoint(single, 0, 4, 5, 6);
        LandmarkPath empty = new LandmarkPath();
        empty.startFrom(0, 0, 0);
        assertEquals(0, empty.size());
    }

    @Test
    void startingFromTheLaunchPointItselfChangesNothing() {
        LandmarkPath path = path(0, 0, 0, 2.5, 0.4, 0, 4.8, 0.3, 0);
        path.startFrom(0, 0, 0);
        assertPoint(path, 0, 0, 0, 0);
        assertPoint(path, 1, 2.5, 0.4, 0);
        assertPoint(path, 2, 4.8, 0.3, 0);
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
