package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class LandmarkDashesTest {
    private static final double EXACT = 1.0E-12;
    private static final double DASH = 0.5;
    private static final double GAP = 0.3;

    @Test
    void aStraightLineStartsWithADashAtItsFirstPointAndRepeatsDashAndGap() {
        List<double[]> pieces = dashes(path(0, 0, 0, 3, 0, 0));
        assertEquals(4, pieces.size());
        assertPiece(pieces.get(0), 0.0, 0, 0, 0.5, 0, 0);
        assertPiece(pieces.get(1), 0.8, 0, 0, 1.3, 0, 0);
        assertPiece(pieces.get(2), 1.6, 0, 0, 2.1, 0, 0);
        assertPiece(pieces.get(3), 2.4, 0, 0, 2.9, 0, 0);
        assertEquals(2.0, total(pieces), EXACT);
    }

    @Test
    void aDashAcrossATickBoundaryBendsIntoTwoPiecesThatMeetOnThePoint() {
        // Along x for a block, then straight down: the second dash, 0.8 to 1.3 along the path, crosses the corner.
        List<double[]> pieces = dashes(path(0, 0, 0, 1, 0, 0, 1, -1, 0));
        assertEquals(4, pieces.size());
        assertPiece(pieces.get(0), 0, 0, 0, 0.5, 0, 0);
        assertPiece(pieces.get(1), 0.8, 0, 0, 1, 0, 0);
        assertPiece(pieces.get(2), 1, 0, 0, 1, -0.3, 0);
        // Measured along the path, not in a straight line from the start: 1.6 along is 0.6 below the corner.
        assertPiece(pieces.get(3), 1, -0.6, 0, 1, -1, 0);
        // The two halves of the bent dash share the corner exactly, not to within rounding.
        assertEquals(pieces.get(1)[3], pieces.get(2)[0]);
        assertEquals(pieces.get(1)[4], pieces.get(2)[1]);
        assertEquals(pieces.get(1)[5], pieces.get(2)[2]);
        assertEquals(0.5 + 0.2 + 0.3 + 0.4, total(pieces), EXACT);
    }

    @Test
    void aDashStillRunningWhenThePathEndsIsCutExactlyOnTheLastPoint() {
        // World coordinates with no short binary form, several ticks long, ending part-way through a dash: the last
        // piece has to end on the impact itself, not on a point interpolated a rounding error away from it.
        // These were picked because interpolating to the end of the last segment misses this point in z by an ulp.
        LandmarkPath path = path(577.98, 99.96, -1.97, 580.84, 99.57, -1.11, 582.79, 99.45, 0.1, 584.66, 98.72, 1.02);
        assertTrue(length(path) % (DASH + GAP) < DASH, "the case needs a path that ends inside a dash");
        List<double[]> pieces = dashes(path);
        double[] last = pieces.get(pieces.size() - 1);
        assertEquals(584.66, last[3]);
        assertEquals(98.72, last[4]);
        assertEquals(1.02, last[5]);
        assertEquals(expectedTotal(length(path)), total(pieces), 1.0E-9);
    }

    @Test
    void aPathEndingInAGapEndsWithTheDashBeforeIt() {
        List<double[]> pieces = dashes(path(0, 0, 0, 0, 0, 1.1));
        assertEquals(2, pieces.size());
        assertPiece(pieces.get(0), 0, 0, 0, 0, 0, 0.5);
        assertPiece(pieces.get(1), 0, 0, 0.8, 0, 0, 1.1);
        pieces = dashes(path(0, 0, 0, 0, 0, 0.7));
        assertEquals(1, pieces.size());
        assertPiece(pieces.get(0), 0, 0, 0, 0, 0, 0.5);
    }

    @Test
    void theDashesOnACurvedFlightAddUpToThePatternAlongItsLength() {
        // An arrow-like arc of 60 ticks: the total drawn is set by the length flown alone, so a dash measured on the
        // wrong length (a straight line from the start, or restarted at every tick) shows up here.
        LandmarkPath path = new LandmarkPath();
        double x = 0.0;
        double y = 0.0;
        double velocityX = 2.4;
        double velocityY = 0.9;
        for (int tick = 0; tick <= 60; tick++) {
            path.add(x, y, 0.37 * x);
            x += velocityX;
            y += velocityY;
            velocityX *= 0.99;
            velocityY = velocityY * 0.99 - 0.05;
        }
        List<double[]> pieces = dashes(path);
        assertEquals(expectedTotal(length(path)), total(pieces), 1.0E-9);
        for (double[] piece : pieces) {
            assertTrue(length(piece) > 0.0, "a piece of no length was handed over");
            assertTrue(length(piece) <= DASH + EXACT, "a piece longer than a dash: " + length(piece));
        }
    }

    @Test
    void aSegmentOfNoLengthIsPassedOverWithoutBreakingThePattern() {
        List<double[]> pieces = dashes(path(0, 0, 0, 0.4, 0, 0, 0.4, 0, 0, 1, 0, 0));
        assertEquals(3, pieces.size());
        assertPiece(pieces.get(0), 0, 0, 0, 0.4, 0, 0);
        assertPiece(pieces.get(1), 0.4, 0, 0, 0.5, 0, 0);
        assertPiece(pieces.get(2), 0.8, 0, 0, 1, 0, 0);
    }

    @Test
    void aDashEndingExactlyOnAPointAddsNothingToTheNextSegment() {
        List<double[]> pieces = dashes(path(0, 0, 0, 0.5, 0, 0, 2, 0, 0));
        assertEquals(3, pieces.size());
        assertPiece(pieces.get(0), 0, 0, 0, 0.5, 0, 0);
        assertPiece(pieces.get(1), 0.8, 0, 0, 1.3, 0, 0);
        assertPiece(pieces.get(2), 1.6, 0, 0, 2, 0, 0);
    }

    @Test
    void aPathWithNothingToDrawHandsOverNothing() {
        assertEquals(0, dashes(new LandmarkPath()).size());
        assertEquals(0, dashes(path(4, 5, 6)).size());
        assertEquals(0, dashes(path(4, 5, 6, 4, 5, 6, 4, 5, 6)).size());
    }

    @Test
    void noGapDrawsThePathWhole() {
        LandmarkPath path = path(0, 0, 0, 1, 0, 0, 1, -1.3, 0);
        List<double[]> pieces = new ArrayList<>();
        LandmarkDashes.along(path, DASH, 0.0, collect(pieces));
        assertEquals(2.3, total(pieces), EXACT);
    }

    @Test
    void aDashNeedsALengthAndAGapCannotBeNegative() {
        LandmarkPath path = path(0, 0, 0, 3, 0, 0);
        List<double[]> pieces = new ArrayList<>();
        for (double dash : new double[] {0.0, -0.5, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> LandmarkDashes.along(path, dash, GAP, collect(pieces)));
        }
        for (double gap : new double[] {-0.1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> LandmarkDashes.along(path, DASH, gap, collect(pieces)));
        }
        assertEquals(0, pieces.size());
    }

    @Test
    void theMarkerCubeIsTwelveEdgesOfThreeDashesWithEveryCornerSolid() {
        List<double[]> pieces = new ArrayList<>();
        LandmarkDashes.cubeEdges(0.25, 3, collect(pieces));
        assertEquals(36, pieces.size());
        assertEquals(3.6, total(pieces), EXACT);
        for (double[] piece : pieces) {
            int axis = axis(piece);
            // Along its edge, a piece is one of the three tenths that are drawn: the two ends and the middle.
            double from = piece[axis];
            double to = piece[axis + 3];
            assertTrue(isNear(from, -0.25) && isNear(to, -0.15) || isNear(from, -0.05) && isNear(to, 0.05)
                || isNear(from, 0.15) && isNear(to, 0.25), "not one of an edge's three dashes: " + from + " to " + to);
            for (int other = 0; other < 3; other++) {
                if (other != axis) {
                    assertEquals(0.25, Math.abs(piece[other]), 0.0, "a piece off the cube's edges");
                    assertEquals(piece[other], piece[other + 3], 0.0, "a piece that is not axis-aligned");
                }
            }
        }
        // Every corner is where exactly three dashes begin or end, exactly on it: each corner is drawn solid.
        for (int corner = 0; corner < 8; corner++) {
            double cornerX = (corner & 1) == 0 ? -0.25 : 0.25;
            double cornerY = (corner & 2) == 0 ? -0.25 : 0.25;
            double cornerZ = (corner & 4) == 0 ? -0.25 : 0.25;
            int touching = 0;
            for (double[] piece : pieces) {
                if (piece[0] == cornerX && piece[1] == cornerY && piece[2] == cornerZ
                        || piece[3] == cornerX && piece[4] == cornerY && piece[5] == cornerZ) {
                    touching++;
                }
            }
            assertEquals(3, touching, "dashes on corner " + cornerX + ", " + cornerY + ", " + cornerZ);
        }
    }

    @Test
    void oneDashAnEdgeDrawsTheEdgesWholeAndACubeNeedsASizeAndADash() {
        List<double[]> pieces = new ArrayList<>();
        LandmarkDashes.cubeEdges(0.25, 1, collect(pieces));
        assertEquals(12, pieces.size());
        for (double[] piece : pieces) {
            assertEquals(-0.25, piece[axis(piece)], 0.0);
            assertEquals(0.25, piece[axis(piece) + 3], 0.0);
        }
        assertThrows(IllegalArgumentException.class, () -> LandmarkDashes.cubeEdges(0.25, 0, collect(pieces)));
        assertThrows(IllegalArgumentException.class, () -> LandmarkDashes.cubeEdges(0.0, 3, collect(pieces)));
        assertThrows(IllegalArgumentException.class, () -> LandmarkDashes.cubeEdges(Double.NaN, 3, collect(pieces)));
    }

    /** What the pattern draws along a length: every whole period's dash, and whatever of the next one fits. */
    private static double expectedTotal(double length) {
        double period = DASH + GAP;
        double whole = Math.floor(length / period);
        return whole * DASH + Math.min(DASH, length - whole * period);
    }

    private static List<double[]> dashes(LandmarkPath path) {
        List<double[]> pieces = new ArrayList<>();
        LandmarkDashes.along(path, DASH, GAP, collect(pieces));
        return pieces;
    }

    private static LandmarkDashes.Sink collect(List<double[]> pieces) {
        return (fromX, fromY, fromZ, toX, toY, toZ) -> pieces.add(new double[] {fromX, fromY, fromZ, toX, toY, toZ});
    }

    private static int axis(double[] piece) {
        for (int axis = 0; axis < 3; axis++) {
            if (piece[axis] != piece[axis + 3]) {
                return axis;
            }
        }
        throw new AssertionError("a piece of no length");
    }

    private static boolean isNear(double value, double expected) {
        return Math.abs(value - expected) <= EXACT;
    }

    private static double total(List<double[]> pieces) {
        double total = 0.0;
        for (double[] piece : pieces) {
            total += length(piece);
        }
        return total;
    }

    private static double length(double[] piece) {
        double dx = piece[3] - piece[0];
        double dy = piece[4] - piece[1];
        double dz = piece[5] - piece[2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double length(LandmarkPath path) {
        double length = 0.0;
        for (int i = 1; i < path.size(); i++) {
            length += length(new double[] {path.x(i - 1), path.y(i - 1), path.z(i - 1), path.x(i), path.y(i),
                path.z(i)});
        }
        return length;
    }

    private static LandmarkPath path(double... coordinates) {
        LandmarkPath path = new LandmarkPath();
        for (int i = 0; i < coordinates.length; i += 3) {
            path.add(coordinates[i], coordinates[i + 1], coordinates[i + 2]);
        }
        return path;
    }

    private static void assertPiece(double[] piece, double fromX, double fromY, double fromZ, double toX, double toY,
                                    double toZ) {
        assertEquals(fromX, piece[0], EXACT, "from x");
        assertEquals(fromY, piece[1], EXACT, "from y");
        assertEquals(fromZ, piece[2], EXACT, "from z");
        assertEquals(toX, piece[3], EXACT, "to x");
        assertEquals(toY, piece[4], EXACT, "to y");
        assertEquals(toZ, piece[5], EXACT, "to z");
    }
}
