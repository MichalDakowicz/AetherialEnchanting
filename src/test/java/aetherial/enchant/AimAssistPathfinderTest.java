package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import aetherial.enchant.AimAssistPathfinder.Cell;

class AimAssistPathfinderTest {
    @Test
    void usesOpeningAndReplansWhenItCloses() {
        Cell start = new Cell(0, 0, 0);
        Cell goal = new Cell(0, 0, 6);
        Set<Cell> wall = Set.of(new Cell(-1, 0, 3), new Cell(0, 0, 3),
            new Cell(1, 0, 3));
        Cell opening = new Cell(1, 0, 3);
        List<Cell> first = AimAssistPathfinder.route(start, goal,
            cell -> cell.y() == 0 && (!wall.contains(cell) || cell.equals(opening))
                && cell.x() >= -1 && cell.x() <= 1);
        assertTrue(first.contains(opening));
        assertEquals(goal, first.getLast());

        List<Cell> closed = AimAssistPathfinder.route(start, goal,
            cell -> cell.y() == 0 && !wall.contains(cell) && cell.x() >= -1 && cell.x() <= 1);
        assertTrue(closed.isEmpty());

        Cell otherOpening = new Cell(-1, 0, 3);
        List<Cell> reopened = AimAssistPathfinder.route(start, goal,
            cell -> cell.y() == 0 && (!wall.contains(cell) || cell.equals(otherOpening))
                && cell.x() >= -1 && cell.x() <= 1);
        assertFalse(reopened.isEmpty());
        assertTrue(reopened.contains(otherOpening));
    }
}
