package aetherial.enchant;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/** Bounded, game-free 3D route search for an arrow-sized opening. */
public final class AimAssistPathfinder {
    private static final int DETOUR_MARGIN = 12;
    private static final int MAX_EXPANSIONS = 2048;
    private static final int[][] STEPS = {
        {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
    };

    private AimAssistPathfinder() {}

    public static List<Cell> route(Cell start, Cell goal, Predicate<Cell> passable) {
        if (start.equals(goal)) {
            return List.of(start);
        }
        Map<Cell, Integer> distance = new HashMap<>();
        Map<Cell, Cell> previous = new HashMap<>();
        Map<Cell, Boolean> clearance = new HashMap<>();
        PriorityQueue<Node> frontier = new PriorityQueue<>(Comparator.comparingInt(Node::estimate)
            .thenComparingInt(Node::heuristic).thenComparingLong(Node::order));
        long order = 0;
        distance.put(start, 0);
        frontier.add(new Node(start, 0, heuristic(start, goal), order++));

        for (int expanded = 0; !frontier.isEmpty() && expanded < MAX_EXPANSIONS;) {
            Node node = frontier.poll();
            if (node.steps() != distance.getOrDefault(node.cell(), Integer.MAX_VALUE)) {
                continue;
            }
            if (node.cell().equals(goal)) {
                List<Cell> path = new ArrayList<>();
                for (Cell cell = goal; cell != null; cell = previous.get(cell)) {
                    path.add(cell);
                }
                return path.reversed();
            }
            expanded++;
            for (int[] step : STEPS) {
                Cell next = new Cell(node.cell().x() + step[0], node.cell().y() + step[1],
                    node.cell().z() + step[2]);
                if (!withinSearch(start, goal, next)
                        || !clearance.computeIfAbsent(next, passable::test)) {
                    continue;
                }
                int steps = node.steps() + 1;
                if (steps >= distance.getOrDefault(next, Integer.MAX_VALUE)) {
                    continue;
                }
                distance.put(next, steps);
                previous.put(next, node.cell());
                frontier.add(new Node(next, steps, heuristic(next, goal), order++));
            }
        }
        // A finite search prevents one trapped arrow from scanning chunks every server tick.
        return List.of();
    }

    private static boolean withinSearch(Cell start, Cell goal, Cell cell) {
        return between(cell.x(), start.x(), goal.x())
            && between(cell.y(), start.y(), goal.y())
            && between(cell.z(), start.z(), goal.z());
    }

    private static boolean between(int value, int start, int goal) {
        return value >= Math.min(start, goal) - DETOUR_MARGIN
            && value <= Math.max(start, goal) + DETOUR_MARGIN;
    }

    private static int heuristic(Cell from, Cell to) {
        return Math.abs(from.x() - to.x()) + Math.abs(from.y() - to.y()) + Math.abs(from.z() - to.z());
    }

    public record Cell(int x, int y, int z) {}

    private record Node(Cell cell, int steps, int heuristic, long order) {
        private int estimate() {
            return this.steps + this.heuristic;
        }
    }
}
