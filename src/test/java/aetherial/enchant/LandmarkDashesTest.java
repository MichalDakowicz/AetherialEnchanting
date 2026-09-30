package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class LandmarkDashesTest {
    private static final double EXACT = 1.0E-12;
    private static final double DEGREE = Math.PI / 180.0;

    @Test
    void aSegmentSeenSideOnIsCutWhereItsAngleReachesEachDashAndGap() {
        // From the origin, a point x along the line z = 1 is atan(x) round from the start: 45 degrees in all.
        List<double[]> pieces = dashes(path(0, 0, 1, 1, 0, 1), 10 * DEGREE, 10 * DEGREE);
        assertEquals(3, pieces.size());
        assertPiece(pieces.get(0), 0, 0, 1, Math.tan(10 * DEGREE), 0, 1);
        assertPiece(pieces.get(1), Math.tan(20 * DEGREE), 0, 1, Math.tan(30 * DEGREE), 0, 1);
        assertPiece(pieces.get(2), Math.tan(40 * DEGREE), 0, 1, 1, 0, 1);
    }

    @Test
    void aRecedingSegmentHasLongerDashesFarOutButEqualAnglesAtTheEye() {
        // Running away from the eye: equal angles are ever longer stretches of the line, which is the whole point.
        LandmarkPath path = path(0.5, 0, 1, 0.5, 0, 11);
        List<double[]> pieces = dashes(path, 2 * DEGREE, 3 * DEGREE);
        assertTrue(pieces.size() >= 4, "too few dashes to compare: " + pieces.size());
        for (int i = 0; i + 1 < pieces.size(); i++) {
            assertEquals(2 * DEGREE, angle(pieces.get(i)), 1.0E-9, "dash " + i + " does not span the dash angle");
            double[] gap = {pieces.get(i)[3], pieces.get(i)[4], pieces.get(i)[5], pieces.get(i + 1)[0],
                pieces.get(i + 1)[1], pieces.get(i + 1)[2]};
            assertEquals(3 * DEGREE, angle(gap), 1.0E-9, "gap after dash " + i + " does not span the gap angle");
            if (i > 0) {
                assertTrue(length(pieces.get(i)) > length(pieces.get(i - 1)), "dash " + i + " is not longer");
            }
        }
    }

    @Test
    void aDashAcrossATickBoundaryBendsIntoTwoPiecesThatMeetExactlyOnThePoint() {
        // The first segment sweeps 45 degrees, so the second dash, 30 to 50, crosses onto the second segment.
        List<double[]> pieces = dashes(path(0, 0, 1, 1, 0, 1, 1, 1, 1), 20 * DEGREE, 10 * DEGREE);
        assertEquals(1.0, pieces.get(1)[3], 0.0);
        assertEquals(0.0, pieces.get(1)[4], 0.0);
        assertEquals(1.0, pieces.get(1)[5], 0.0);
        assertEquals(pieces.get(1)[3], pieces.get(2)[0], 0.0);
        assertEquals(pieces.get(1)[4], pieces.get(2)[1], 0.0);
        assertEquals(pieces.get(1)[5], pieces.get(2)[2], 0.0);
        assertEquals(20 * DEGREE, angle(pieces.get(1)) + angle(pieces.get(2)), 1.0E-9);
    }

    @Test
    void theDashesOnACurvedFlightCoverThePatternAlongTheAngleItSweeps() {
        // An arrow-like arc seen from a camera off to one side and behind: however the ticks fall, the angle drawn
        // is the pattern's share of the angle swept, so a dash measured wrongly (in blocks, or restarted every
        // tick) shows up here.
        LandmarkPath path = new LandmarkPath();
        double x = 0.2;
        double y = -0.06;
        double z = 0.2;
        double velocityZ = 2.9;
        double velocityY = 0.8;
        for (int tick = 0; tick <= 40; tick++) {
            path.add(x, y, z);
            z += velocityZ;
            y += velocityY;
            x += 0.05;
            velocityZ *= 0.99;
            velocityY = velocityY * 0.99 - 0.05;
        }
        double dash = 1.2 * DEGREE;
        double gap = 3.0 * DEGREE;
        List<double[]> pieces = dashes(path, dash, gap);
        double swept = 0.0;
        for (int i = 1; i < path.size(); i++) {
            swept += angle(new double[] {path.x(i - 1), path.y(i - 1), path.z(i - 1), path.x(i), path.y(i),
                path.z(i)});
        }
        double drawn = 0.0;
        for (double[] piece : pieces) {
            assertTrue(length(piece) > 0.0, "a piece of no length was handed over");
            drawn += angle(piece);
        }
        double period = dash + gap;
        double whole = Math.floor(swept / period);
        assertEquals(whole * dash + Math.min(dash, swept - whole * period), drawn, 1.0E-9);
        // The last dash, if the path ends inside one, ends exactly on the path's last point.
        if (swept - whole * period < dash) {
            double[] last = pieces.get(pieces.size() - 1);
            assertEquals(path.x(path.size() - 1), last[3], 0.0);
            assertEquals(path.y(path.size() - 1), last[4], 0.0);
            assertEquals(path.z(path.size() - 1), last[5], 0.0);
        }
    }

    @Test
    void segmentsWithNoAngleArePassedOverWithoutBreakingThePattern() {
        // A repeated point, then a segment running straight through the eye, then an ordinary one.
        LandmarkPath path = path(0, 0, 1, 0, 0, 1, 0, 0, -1, 1, 0, -1);
        List<double[]> pieces = dashes(path, 10 * DEGREE, 10 * DEGREE);
        assertEquals(3, pieces.size());
        for (double[] piece : pieces) {
            for (double coordinate : piece) {
                assertTrue(Double.isFinite(coordinate), "a piece with a coordinate that is not a number");
            }
        }
        assertPiece(pieces.get(0), 0, 0, -1, Math.tan(10 * DEGREE), 0, -1);
        // A segment with an end on the eye itself is passed over as well.
        assertEquals(0, dashes(path(0, 0, 0, 1, 0, 1), 10 * DEGREE, 10 * DEGREE).size());
    }

    @Test
    void aPathWithNothingToDrawHandsOverNothing() {
        assertEquals(0, dashes(new LandmarkPath(), DEGREE, DEGREE).size());
        assertEquals(0, dashes(path(4, 5, 6), DEGREE, DEGREE).size());
        assertEquals(0, dashes(path(4, 5, 6, 4, 5, 6, 4, 5, 6), DEGREE, DEGREE).size());
    }

    @Test
    void aDashAndAGapNeedAnAngle() {
        LandmarkPath path = path(0, 0, 1, 1, 0, 1);
        List<double[]> pieces = new ArrayList<>();
        for (double bad : new double[] {0.0, -DEGREE, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                () -> LandmarkDashes.byViewAngle(path, 0, 0, 0, bad, DEGREE, collect(pieces)));
            assertThrows(IllegalArgumentException.class,
                () -> LandmarkDashes.byViewAngle(path, 0, 0, 0, DEGREE, bad, collect(pieces)));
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

    /** The path's dashes as seen from the origin. */
    private static List<double[]> dashes(LandmarkPath path, double dash, double gap) {
        List<double[]> pieces = new ArrayList<>();
        LandmarkDashes.byViewAngle(path, 0, 0, 0, dash, gap, collect(pieces));
        return pieces;
    }

    /** The angle a piece spans as seen from the origin. */
    private static double angle(double[] piece) {
        double crossX = piece[1] * piece[5] - piece[2] * piece[4];
        double crossY = piece[2] * piece[3] - piece[0] * piece[5];
        double crossZ = piece[0] * piece[4] - piece[1] * piece[3];
        return Math.atan2(Math.sqrt(crossX * crossX + crossY * crossY + crossZ * crossZ),
            piece[0] * piece[3] + piece[1] * piece[4] + piece[2] * piece[5]);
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
