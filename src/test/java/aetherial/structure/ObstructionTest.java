package aetherial.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The line from the altar to a component, tested without a game.
 *
 * <p>Section 2 names the dimming factor as one of the two numbers every balance complaint will be about, so
 * almost nothing here asserts the factor itself — {@link Obstruction#DIM_PER_WALL} is still-open question 11.
 * What is asserted are the rules a room has to obey: that a wall costs something, that it never costs
 * everything, and that a component does not dim itself.
 */
class ObstructionTest {
    /** A world with nothing in it. The common case, and the one a clear room should reproduce. */
    private static final Obstruction.Blocking EMPTY = (x, y, z) -> false;

    /** A wall of full cubes at one x, the shape a player actually builds. */
    private static Obstruction.Blocking wallAtX(int wallX) {
        return (x, y, z) -> x == wallX;
    }

    @Nested
    @DisplayName("a clear line")
    class Clear {
        @Test
        @DisplayName("leaves a component at its full weight")
        void isUndimmed() {
            assertEquals(1.0, Obstruction.clearness(0, 0, 0, 5, 0, 0, EMPTY), 1.0e-9);
            assertEquals(0, Obstruction.wallsBetween(0, 0, 0, 5, 0, 0, EMPTY));
        }

        @Test
        @DisplayName("stays clear along a diagonal, where a naive line would cut a corner")
        void isUndimmedDiagonally() {
            assertEquals(1.0, Obstruction.clearness(0, 0, 0, 4, 3, 2, EMPTY), 1.0e-9);
        }
    }

    @Nested
    @DisplayName("the endpoints")
    class Endpoints {
        @Test
        @DisplayName("do not let a component dim itself")
        void componentDoesNotBlockItself() {
            // A Brazier and a shelf are both full cubes. Without excluding the endpoint, every one of them
            // would dim itself to the floor for the crime of existing -- in every room, invisibly.
            //
            // In a wholly solid world, the line from (0,0,0) to (3,0,0) passes through exactly two blocks that
            // are neither the altar nor the component: (1,0,0) and (2,0,0). Three would mean the component was
            // counting itself, and four would mean the altar was too.
            Obstruction.Blocking everythingSolid = (x, y, z) -> true;
            assertEquals(2, Obstruction.wallsBetween(0, 0, 0, 3, 0, 0, everythingSolid),
                    "only the blocks strictly between the two should count");
        }

        @Test
        @DisplayName("do not let the altar obstruct its own view")
        void altarDoesNotBlockItself() {
            Obstruction.Blocking onlyAltar = (x, y, z) -> x == 0 && y == 0 && z == 0;
            assertEquals(0, Obstruction.wallsBetween(0, 0, 0, 4, 0, 0, onlyAltar));
        }

        @Test
        @DisplayName("make a component standing on the altar perfectly clear")
        void sameBlockIsClear() {
            assertEquals(1.0, Obstruction.clearness(2, 2, 2, 2, 2, 2, EMPTY), 1.0e-9);
        }
    }

    @Nested
    @DisplayName("a wall")
    class Walls {
        @Test
        @DisplayName("dims a component without disabling it")
        void dimsButNeverDisables() {
            double clearness = Obstruction.clearness(0, 0, 0, 5, 0, 0, wallAtX(2));
            assertTrue(clearness < 1.0, "a wall should cost something");
            assertTrue(clearness >= StructureCurve.MIN_WEIGHT, "a wall should never cost everything");
        }

        @Test
        @DisplayName("costs more when there are more of them")
        void thickerIsDimmer() {
            Obstruction.Blocking two = (x, y, z) -> x == 2 || x == 3;
            assertTrue(Obstruction.clearness(0, 0, 0, 6, 0, 0, two)
                    < Obstruction.clearness(0, 0, 0, 6, 0, 0, wallAtX(2)));
        }

        @Test
        @DisplayName("never dims past the floor, however thick")
        void neverFallsThroughTheFloor() {
            // Section 2: obstruction dims a component and never disables one. A component walled in on every
            // side still counts, for the least -- a weight of zero would be a disabled component under another
            // name, which is the rule vanilla's bookshelf line-of-sight check gets wrong.
            Obstruction.Blocking solid = (x, y, z) -> true;
            assertTrue(StructureCurve.weigh(Obstruction.clearness(0, 0, 0, 40, 0, 0, solid))
                    >= StructureCurve.MIN_WEIGHT);
        }

        @Test
        @DisplayName("is found even when the line crosses it at a shallow angle")
        void isNotMissedDiagonally() {
            // The reason this walks voxels properly instead of sampling the segment at fixed steps: a wall
            // crossed at a shallow angle is exactly what fixed-step sampling walks through without noticing,
            // and a player who built that wall would be told it costs nothing.
            assertTrue(Obstruction.wallsBetween(0, 0, 0, 8, 1, 0, wallAtX(4)) > 0);
            assertTrue(Obstruction.wallsBetween(0, 0, 0, 8, 7, 6, wallAtX(4)) > 0);
        }
    }

    @Nested
    @DisplayName("the walk itself")
    class Walk {
        @Test
        @DisplayName("visits a connected run of blocks and terminates in every direction")
        void terminatesEverywhere() {
            // A scan walks arbitrary player-built rooms in every direction, including the degenerate ones. A
            // hang here would be a frozen server rather than a wrong number, which is why this sweeps the whole
            // neighbourhood rather than testing one nice diagonal.
            for (int dx = -4; dx <= 4; dx++) {
                for (int dy = -4; dy <= 4; dy++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        Set<String> visited = new HashSet<>();
                        Obstruction.Blocking record = (x, y, z) -> {
                            visited.add(x + "," + y + "," + z);
                            return false;
                        };
                        assertEquals(0, Obstruction.wallsBetween(0, 0, 0, dx, dy, dz, record));
                        int chebyshev = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
                        assertTrue(visited.size() <= Math.abs(dx) + Math.abs(dy) + Math.abs(dz) + 1,
                                "walked more blocks than the segment can pass through at " + dx + "," + dy + "," + dz);
                        assertTrue(chebyshev <= 1 || !visited.isEmpty(),
                                "walked nothing between two blocks that are not adjacent");
                    }
                }
            }
        }

        @Test
        @DisplayName("gives the same answer in both directions")
        void isSymmetric() {
            // Not required by anything, but a room where moving the altar and the component swapped their
            // answer would be a bug nobody could describe.
            Obstruction.Blocking wall = wallAtX(3);
            assertEquals(Obstruction.wallsBetween(0, 0, 0, 6, 2, 1, wall),
                         Obstruction.wallsBetween(6, 2, 1, 0, 0, 0, wall));
        }
    }
}
