package aetherial.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class RitualDrawerLayoutTest {
    @Test
    void usesActualTotalsAndDropsEmptyCategories() {
        var fields = RitualDrawerLayout.fields(new int[] {0, 130, 0, 4});
        assertEquals(List.of(1, 3), fields.stream().map(RitualDrawerLayout.Field::category).toList());
        assertEquals(List.of(130, 4), fields.stream().map(RitualDrawerLayout.Field::count).toList());
        assertEquals(5.0, fields.get(0).x());
        assertEquals(11.0, fields.get(1).x());
        assertTrue(RitualDrawerLayout.fields(new int[4]).isEmpty());
    }

    @Test
    void centersSingleFieldAndIncompleteRows() {
        var single = RitualDrawerLayout.fields(new int[] {0, 64, 0, 0}).getFirst();
        assertEquals(8.0, single.x());
        assertEquals(7.0, single.y());
        assertEquals(12.0, single.width());
        assertEquals(10.0, single.height());
        assertEquals(8.0, RitualDrawerLayout.fields(new int[] {1, 1, 1}).getLast().x());
    }

    @Test
    void futureRostersFitWithoutOverlapsOrAFieldLimit() {
        for (int size = 1; size <= 25; size++) {
            int[] counts = new int[size];
            java.util.Arrays.fill(counts, 64);
            var fields = RitualDrawerLayout.fields(counts);
            assertEquals(size, fields.size());
            for (var field : fields) {
                assertTrue(field.x() - field.width() / 2 >= 2 - 1e-9);
                assertTrue(field.x() + field.width() / 2 <= 14 + 1e-9);
                assertTrue(field.y() - field.height() / 2 >= 2 - 1e-9);
                assertTrue(field.y() + field.height() / 2 <= 12 + 1e-9);
                for (var other : fields) {
                    if (field == other) continue;
                    assertTrue(Math.abs(field.x() - other.x()) >= (field.width() + other.width()) / 2 - 1e-9
                        || Math.abs(field.y() - other.y()) >= (field.height() + other.height()) / 2 - 1e-9);
                }
            }
        }
    }
}
