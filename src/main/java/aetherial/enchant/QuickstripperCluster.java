package aetherial.enchant;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Bounded 26-neighbor traversal, independent of world state and item interactions. */
public final class QuickstripperCluster {
    public record Node(int x, int y, int z) {
        public Node offset(int dx, int dy, int dz) {
            return new Node(this.x + dx, this.y + dy, this.z + dz);
        }
    }

    private QuickstripperCluster() {}

    public static List<Node> select(Node origin, int limit, Predicate<Node> matches) {
        if (limit <= 0) return List.of();
        ArrayDeque<Node> queue = new ArrayDeque<>();
        Set<Node> seen = new HashSet<>();
        List<Node> result = new ArrayList<>();
        queue.add(origin);
        seen.add(origin);
        while (!queue.isEmpty() && result.size() < limit) {
            Node current = queue.removeFirst();
            result.add(current);
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Node neighbor = current.offset(dx, dy, dz);
                        if (seen.add(neighbor) && matches.test(neighbor)) queue.addLast(neighbor);
                    }
                }
            }
        }
        return result;
    }
}
