package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import aetherial.enchant.HarvestArea.Offset;

/**
 * Harvester's square, without a world.
 *
 * <p>The edge worth an assertion is the jump from 5x5 to 9x9: it looks like a typo, was checked with the user
 * and is intended, and a "tidy" edit to 7x7 would pass every other test in the suite.
 */
class HarvestAreaTest {
    @Test
    @DisplayName("levels I to III reach 1, 2 and 4 columns each way — 3x3, 5x5 and 9x9, with no 7x7")
    void halfWidthsSkipSeven() {
        assertEquals(1, HarvestArea.halfWidth(1));
        assertEquals(2, HarvestArea.halfWidth(2));
        assertEquals(4, HarvestArea.halfWidth(3));
    }

    @Test
    @DisplayName("the square holds side times side columns")
    void countsFollowTheSide() {
        assertEquals(9, HarvestArea.offsets(1).size());
        assertEquals(25, HarvestArea.offsets(2).size());
        assertEquals(81, HarvestArea.offsets(3).size());
    }

    @Test
    @DisplayName("no enchantment reaches nothing, not even the clicked column")
    void levelZeroIsEmpty() {
        assertEquals(0, HarvestArea.halfWidth(0));
        assertTrue(HarvestArea.offsets(0).isEmpty());
        assertTrue(HarvestArea.offsets(-3).isEmpty());
    }

    @Test
    @DisplayName("a level past the top acts as the top, however absurd")
    void clampsTheLevel() {
        assertEquals(4, HarvestArea.halfWidth(4));
        assertEquals(4, HarvestArea.halfWidth(Integer.MAX_VALUE));
    }

    @Test
    @DisplayName("the square is centred, with the clicked column first")
    void centredWithTheClickFirst() {
        for (int level = 1; level <= 3; level++) {
            List<Offset> cells = HarvestArea.offsets(level);
            int half = HarvestArea.halfWidth(level);
            assertEquals(new Offset(0, 0), cells.get(0));
            assertEquals(cells.size(), new HashSet<>(cells).size());
            for (Offset cell : cells) {
                assertTrue(Math.abs(cell.dx()) <= half && Math.abs(cell.dz()) <= half, "outside the square: " + cell);
            }
        }
    }

    @Test
    @DisplayName("columns nearest the click come first, so limited seeds replant the ones aimed at")
    void nearestFirst() {
        int previous = 0;
        for (Offset cell : HarvestArea.offsets(3)) {
            int distance = cell.dx() * cell.dx() + cell.dz() * cell.dz();
            assertTrue(distance >= previous, "out of order at " + cell);
            previous = distance;
        }
    }

    @Test
    @DisplayName("the same click always gives the same order")
    void orderIsDeterministic() {
        assertEquals(HarvestArea.offsets(3), HarvestArea.offsets(3));
    }
}
