package aetherial.enchant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/** Game-free, bounded A* search; collision and chunk availability come from its caller. */
public final class MagnetRoute {
    public record Cell(int x, int y, int z) {}
    private record Candidate(Cell cell, int cost, int remaining, long sequence) {
        int score() { return this.cost + this.remaining; }
    }
    private static final int[][] OFFSETS = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1},
        {0, 1, 0}, {0, -1, 0}};

    private MagnetRoute() {}

    public static List<Cell> find(Cell start, Cell goal, int limit, int budget, Predicate<Cell> passable) {
        PriorityQueue<Candidate> queue = new PriorityQueue<>(Comparator.comparingInt(Candidate::score)
            .thenComparingInt(Candidate::remaining).thenComparingLong(Candidate::sequence));
        Map<Cell, Cell> previous = new HashMap<>();
        Map<Cell, Integer> cost = new HashMap<>();
        long sequence = 0;
        cost.put(start, 0);
        queue.add(new Candidate(start, 0, distance(start, goal), sequence++));
        while (!queue.isEmpty()) {
            Candidate current = queue.remove();
            if (current.cost != cost.get(current.cell)) continue;
            if (current.cell.equals(goal)) return unwind(previous, start, goal);
            for (int[] offset : OFFSETS) {
                Cell next = new Cell(current.cell.x + offset[0], current.cell.y + offset[1],
                    current.cell.z + offset[2]);
                int nextCost = current.cost + 1;
                if (Math.abs(next.x - start.x) > limit || Math.abs(next.y - start.y) > limit
                        || Math.abs(next.z - start.z) > limit
                        || nextCost >= cost.getOrDefault(next, Integer.MAX_VALUE)
                        || (!cost.containsKey(next) && cost.size() >= budget) || !passable.test(next)) continue;
                previous.put(next, current.cell);
                cost.put(next, nextCost);
                queue.add(new Candidate(next, nextCost, distance(next, goal), sequence++));
            }
        }
        return List.of();
    }

    private static int distance(Cell first, Cell second) {
        return Math.abs(first.x - second.x) + Math.abs(first.y - second.y) + Math.abs(first.z - second.z);
    }

    private static List<Cell> unwind(Map<Cell, Cell> previous, Cell start, Cell end) {
        ArrayList<Cell> result = new ArrayList<>();
        for (Cell step = end; !step.equals(start); step = previous.get(step)) result.add(step);
        result.add(start);
        Collections.reverse(result);
        return List.copyOf(result);
    }
}
