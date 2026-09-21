package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import aetherial.enchant.VeinFill.Cell;

/**
 * The vein walk, without a world.
 *
 * <p>Every rule here is one somebody will want to change, and none of them announces itself when it goes wrong:
 * a walk that stopped at six neighbours would leave half of an ordinary iron vein in the wall, a depth-first one
 * would punch a tunnel through the middle of a big vein and stop, and one that included the origin would double
 * the drop of the block the player actually hit. All three read as "the enchantment is a bit odd" rather than as
 * a bug, which is why they are assertions instead of comments.
 */
class VeinFillTest {
    private static final Cell ORIGIN = new Cell(0, 0, 0);

    /** A vein made of exactly the cells given. Everything else is stone. */
    private static VeinFill.PartOfVein vein(Set<Cell> cells) {
        return cells::contains;
    }

    private static Set<Cell> cells(Cell... cells) {
        return new HashSet<>(List.of(cells));
    }

    @Nested
    @DisplayName("the walk")
    class Walk {
        @Test
        @DisplayName("never returns the block the player struck")
        void excludesTheOrigin() {
            List<Cell> found = VeinFill.around(ORIGIN, 8, vein(cells(ORIGIN, new Cell(1, 0, 0))));

            // The origin is broken by the game. Returning it would mean this mod breaks it a second time, and
            // the only visible symptom would be a doubled drop.
            assertFalse(found.contains(ORIGIN));
            assertEquals(List.of(new Cell(1, 0, 0)), found);
        }

        @Test
        @DisplayName("follows a diagonal, because that is how vanilla scatters an ore vein")
        void followsDiagonals() {
            Cell diagonal = new Cell(1, 1, 1);
            List<Cell> found = VeinFill.around(ORIGIN, 8, vein(cells(ORIGIN, diagonal)));

            // A six-neighbour walk gives nothing here and leaves half of a real vein in the wall.
            assertEquals(List.of(diagonal), found);
        }

        @Test
        @DisplayName("crosses a gap only through a block of the vein, never through stone")
        void doesNotJumpGaps() {
            Cell far = new Cell(3, 0, 0);
            List<Cell> found = VeinFill.around(ORIGIN, 8, vein(cells(ORIGIN, far)));

            assertTrue(found.isEmpty(), "reached " + found + " across two blocks of stone");
        }

        @Test
        @DisplayName("takes a whole connected vein when the limit allows")
        void takesTheWholeVein() {
            Set<Cell> ore = cells(ORIGIN,
                new Cell(1, 0, 0), new Cell(2, 0, 0), new Cell(2, 1, 0), new Cell(2, 1, 1));

            List<Cell> found = VeinFill.around(ORIGIN, 16, vein(ore));

            assertEquals(4, found.size());
            assertTrue(ore.containsAll(found));
        }
    }

    @Nested
    @DisplayName("the limit")
    class Limit {
        @Test
        @DisplayName("is obeyed exactly")
        void stopsAtTheLimit() {
            Set<Cell> ore = cells(ORIGIN,
                new Cell(1, 0, 0), new Cell(2, 0, 0), new Cell(3, 0, 0), new Cell(4, 0, 0));

            assertEquals(2, VeinFill.around(ORIGIN, 2, vein(ore)).size());
        }

        @Test
        @DisplayName("of zero or less returns nothing and asks the world nothing")
        void zeroLimitIsFree() {
            AtomicInteger asks = new AtomicInteger();
            VeinFill.PartOfVein counting = cell -> {
                asks.incrementAndGet();
                return true;
            };

            assertTrue(VeinFill.around(ORIGIN, 0, counting).isEmpty());
            assertTrue(VeinFill.around(ORIGIN, -1, counting).isEmpty());

            // Not merely an empty answer: a level that has earned no reach must not pay for a scan either.
            assertEquals(0, asks.get());
        }

        @Test
        @DisplayName("takes the blocks nearest the player rather than one arm of the vein")
        void takesTheNearestFirst() {
            // A plus shape: four arms of three, all connected only through the origin. A breadth-first walk
            // takes one from each arm before it takes a second from any; a depth-first one would take three
            // from a single arm and leave a hole through the middle of the vein.
            Set<Cell> ore = cells(ORIGIN,
                new Cell(1, 0, 0), new Cell(2, 0, 0), new Cell(3, 0, 0),
                new Cell(-1, 0, 0), new Cell(-2, 0, 0), new Cell(-3, 0, 0),
                new Cell(0, 0, 1), new Cell(0, 0, 2), new Cell(0, 0, 3),
                new Cell(0, 0, -1), new Cell(0, 0, -2), new Cell(0, 0, -3));

            List<Cell> found = VeinFill.around(ORIGIN, 4, vein(ore));

            assertEquals(4, found.size());
            for (Cell cell : found) {
                int distance = Math.abs(cell.x()) + Math.abs(cell.y()) + Math.abs(cell.z());
                assertEquals(1, distance, cell + " is not one of the four blocks touching the origin");
            }
        }
    }

    @Nested
    @DisplayName("the world reads")
    class WorldReads {
        @Test
        @DisplayName("ask about each position once, however many neighbours touch it")
        void asksOncePerPosition() {
            AtomicInteger asks = new AtomicInteger();
            Set<Cell> asked = new HashSet<>();
            VeinFill.PartOfVein counting = cell -> {
                asks.incrementAndGet();
                assertTrue(asked.add(cell), cell + " was asked about twice");
                return false;
            };

            // A solid 3x3x3 of stone around the origin: every one of the twenty-six neighbours is reachable
            // from several others. Without the seen-set the count would be far higher than twenty-six, and
            // every one of those is a block-state read in a real world.
            VeinFill.around(ORIGIN, 64, counting);

            assertEquals(26, asks.get());
        }
    }
}
