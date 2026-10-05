package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class MagnetRouteTest {
    @Test
    void routesThroughOnlyOpeningInThreeDimensionalBarrier() {
        var start = new MagnetRoute.Cell(0, 0, 0);
        var goal = new MagnetRoute.Cell(4, 2, 0);
        var path = MagnetRoute.find(start, goal, 6, 1200,
            cell -> cell.x() != 2 || (cell.y() == 3 && cell.z() == 1));
        assertFalse(path.isEmpty());
        assertTrue(path.contains(new MagnetRoute.Cell(2, 3, 1)));
        assertEquals(goal, path.getLast());
        for (int i = 1; i < path.size(); i++) {
            var first = path.get(i - 1); var second = path.get(i);
            assertEquals(1, Math.abs(first.x() - second.x()) + Math.abs(first.y() - second.y())
                + Math.abs(first.z() - second.z()));
        }
    }

    @Test
    void sealedGoalReturnsNoPathWithinSearchBudget() {
        AtomicInteger calls = new AtomicInteger();
        var result = MagnetRoute.find(new MagnetRoute.Cell(0, 0, 0), new MagnetRoute.Cell(4, 0, 0),
            6, 80, cell -> { calls.incrementAndGet(); return cell.x() != 3; });
        assertTrue(result.isEmpty());
        assertTrue(calls.get() <= 80 * 6);
    }
}
