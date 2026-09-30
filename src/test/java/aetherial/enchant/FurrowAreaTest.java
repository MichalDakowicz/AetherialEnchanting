package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import aetherial.enchant.FurrowArea.Offset;

/**
 * Furrow's square, without a world.
 *
 * <p>The edges here are the ones a player finds by standing in a field: a 2x2 that grows away from where they
 * are looking, a 4x4 with the clicked block on the wrong edge, a square that forgets to include the block they
 * clicked. None of them fails loudly, and all of them read as "furrow tilled the wrong patch".
 */
class FurrowAreaTest {
    private static Set<Offset> square(int fromX, int toX, int fromZ, int toZ) {
        Set<Offset> cells = new HashSet<>();
        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                cells.add(new Offset(x, z));
            }
        }
        return cells;
    }

    @Test
    @DisplayName("the side is the level plus one, and nothing at level zero")
    void sideFollowsTheLevel() {
        assertEquals(0, FurrowArea.side(0));
        assertEquals(2, FurrowArea.side(1));
        assertEquals(3, FurrowArea.side(2));
        assertEquals(4, FurrowArea.side(3));
    }

    @Test
    @DisplayName("a level past the top acts as the top, however absurd")
    void clampsTheLevel() {
        assertEquals(4, FurrowArea.side(4));
        assertEquals(4, FurrowArea.side(Integer.MAX_VALUE));
        assertEquals(0, FurrowArea.side(-1));
    }

    @Test
    @DisplayName("no enchantment, no cells — not even the clicked block")
    void levelZeroIsEmpty() {
        assertTrue(FurrowArea.offsets(0, true, true).isEmpty());
    }

    @Test
    @DisplayName("a 3x3 is centred on the click whichever way the crosshair leans")
    void oddSquareIsCentred() {
        Set<Offset> expected = square(-1, 1, -1, 1);
        for (boolean x : new boolean[] {true, false}) {
            for (boolean z : new boolean[] {true, false}) {
                assertEquals(expected, new HashSet<>(FurrowArea.offsets(2, x, z)));
            }
        }
    }

    @Test
    @DisplayName("a 2x2 is the click and the three blocks toward the crosshair")
    void twoByTwoLeansTowardTheCrosshair() {
        assertEquals(square(0, 1, 0, 1), new HashSet<>(FurrowArea.offsets(1, true, true)));
        assertEquals(square(-1, 0, 0, 1), new HashSet<>(FurrowArea.offsets(1, false, true)));
        assertEquals(square(0, 1, -1, 0), new HashSet<>(FurrowArea.offsets(1, true, false)));
        assertEquals(square(-1, 0, -1, 0), new HashSet<>(FurrowArea.offsets(1, false, false)));
    }

    @Test
    @DisplayName("a 4x4 has the clicked block in its middle four, biased toward the crosshair")
    void fourByFourLeansTowardTheCrosshair() {
        assertEquals(square(-1, 2, -1, 2), new HashSet<>(FurrowArea.offsets(3, true, true)));
        assertEquals(square(-2, 1, -2, 1), new HashSet<>(FurrowArea.offsets(3, false, false)));
        assertEquals(square(-2, 1, -1, 2), new HashSet<>(FurrowArea.offsets(3, false, true)));
    }

    @Test
    @DisplayName("the clicked block is always in the square, and always first")
    void clickedBlockComesFirst() {
        for (int level = 1; level <= 3; level++) {
            for (boolean x : new boolean[] {true, false}) {
                for (boolean z : new boolean[] {true, false}) {
                    List<Offset> cells = FurrowArea.offsets(level, x, z);
                    // Vanilla tills the clicked block; if it were not first, a dying hoe could spend its last
                    // point on a neighbour and leave the block the player actually aimed at untouched.
                    assertEquals(new Offset(0, 0), cells.get(0));
                    assertEquals(cells.size(), new HashSet<>(cells).size());
                }
            }
        }
    }

    @Test
    @DisplayName("cells are nearest the click first, so a hoe that runs out still did the blocks aimed at")
    void nearestFirst() {
        List<Offset> cells = FurrowArea.offsets(3, true, true);
        assertEquals(16, cells.size());
        int previous = 0;
        for (Offset cell : cells) {
            int distance = cell.dx() * cell.dx() + cell.dz() * cell.dz();
            assertTrue(distance >= previous, "out of order at " + cell);
            previous = distance;
        }
    }

    @Test
    @DisplayName("the same click always gives the same order")
    void orderIsDeterministic() {
        assertEquals(FurrowArea.offsets(3, false, true), FurrowArea.offsets(3, false, true));
    }
}
