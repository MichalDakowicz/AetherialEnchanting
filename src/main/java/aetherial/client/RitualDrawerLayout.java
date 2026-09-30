package aetherial.client;

import java.util.ArrayList;
import java.util.List;

/**
 * Fits occupied reagent groups onto the front, independent of Minecraft and the current recipe roster.
 *
 * <p>Zero stock never reserves an empty field. A nearly square grid keeps icons readable as recipes gain
 * categories; an incomplete last row is centered rather than leaving a lopsided unused column.
 */
public final class RitualDrawerLayout {
    public record Field(int category, int count, double x, double y, double width, double height) {}

    private RitualDrawerLayout() {}

    public static List<Field> fields(int[] stockCounts) {
        List<Integer> occupied = new ArrayList<>();
        for (int category = 0; category < stockCounts.length; category++) {
            if (stockCounts[category] < 0) throw new IllegalArgumentException("negative reagent stock");
            if (stockCounts[category] > 0) occupied.add(category);
        }
        if (occupied.isEmpty()) return List.of();
        int columns = (int) Math.ceil(Math.sqrt(occupied.size()));
        int rows = (occupied.size() + columns - 1) / columns;
        double width = 12.0 / columns;
        double height = 10.0 / rows;
        List<Field> result = new ArrayList<>();
        for (int index = 0; index < occupied.size(); index++) {
            int row = index / columns;
            int rowSize = Math.min(columns, occupied.size() - row * columns);
            double x = 8.0 - rowSize * width / 2.0 + (index % columns + 0.5) * width;
            double y = 12.0 - (row + 0.5) * height;
            int category = occupied.get(index);
            result.add(new Field(category, stockCounts[category], x, y, width, height));
        }
        return List.copyOf(result);
    }
}
