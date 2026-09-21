package aetherial.enchant;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Which blocks belong to the vein the player just struck.
 *
 * <p>A breadth-first walk outward from one position, over everything the caller calls part of the vein, capped
 * at a number of blocks. Game-free and unit-tested, per the workspace rule: this is a graph algorithm with a
 * cap and a tie-break, and every one of its edges is a rule somebody will want to change later.
 *
 * <p><b>Twenty-six neighbours, not six.</b> Vanilla scatters an ore vein with diagonal adjacency, so a walk
 * that only stepped along faces would stop in the middle of an ordinary iron vein and leave half of it in the
 * wall — which reads as the enchantment being broken rather than as a rule. The cost is that a diagonal touch
 * through a corner counts as connected, which is the same rule the ore generator used to place it.
 *
 * <p><b>Breadth-first, so the cap takes the nearest blocks.</b> When a vein is larger than the limit the player
 * gets the part around where they were digging rather than an arbitrary branch of it. A depth-first walk would
 * shoot off along one arm and stop, leaving a hole through the middle of the vein and the rest untouched.
 *
 * <p><b>Deterministic.</b> Neighbours are visited in a fixed order, so the same vein and the same limit give
 * the same blocks every time. That is what makes the behaviour testable at all, and it is why the offsets below
 * are generated in a stated order rather than held in a set.
 *
 * <p><b>The origin is never in the result.</b> The block the player struck is broken by the game, not by this
 * mod — returning it would mean breaking it twice, and the difference would show up as a doubled drop.
 */
public final class VeinFill {
    /** One block position. A record rather than a {@code BlockPos} so that this class stays game-free. */
    public record Cell(int x, int y, int z) {
        Cell offset(int dx, int dy, int dz) {
            return new Cell(this.x + dx, this.y + dy, this.z + dz);
        }
    }

    /** Whether a position is part of the vein. The caller compares block states; this class does not care. */
    @FunctionalInterface
    public interface PartOfVein {
        boolean test(Cell cell);
    }

    /**
     * The twenty-six neighbours of a cell, in a fixed order.
     *
     * <p>Built once. The order is x, then y, then z ascending, which is arbitrary but <i>stated</i> — the point
     * is that it never changes, not that it is the best one.
     */
    private static final int[][] NEIGHBOURS = neighbours();

    private VeinFill() {}

    private static int[][] neighbours() {
        int[][] offsets = new int[26][];
        int i = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 || dy != 0 || dz != 0) {
                        offsets[i++] = new int[] {dx, dy, dz};
                    }
                }
            }
        }
        return offsets;
    }

    /**
     * Every block of the vein around {@code origin}, excluding the origin, at most {@code limit} of them.
     *
     * @param limit how many extra blocks may come out. Zero or less returns nothing, which is the honest answer
     *              for an enchantment level that has not earned any reach yet.
     */
    public static List<Cell> around(Cell origin, int limit, PartOfVein partOfVein) {
        List<Cell> found = new ArrayList<>();
        if (limit <= 0) {
            return found;
        }

        Set<Cell> seen = new HashSet<>();
        Deque<Cell> queue = new ArrayDeque<>();
        seen.add(origin);
        queue.add(origin);

        while (!queue.isEmpty() && found.size() < limit) {
            Cell cell = queue.poll();

            for (int[] offset : NEIGHBOURS) {
                if (found.size() >= limit) {
                    break;
                }

                Cell next = cell.offset(offset[0], offset[1], offset[2]);

                // Marked seen whether or not it is part of the vein, so a block that fails the test is asked
                // about once rather than once per neighbour that touches it. On a dense vein that is the
                // difference between twenty-six world reads per block and one.
                if (!seen.add(next)) {
                    continue;
                }
                if (!partOfVein.test(next)) {
                    continue;
                }

                found.add(next);
                queue.add(next);
            }
        }
        return found;
    }
}
