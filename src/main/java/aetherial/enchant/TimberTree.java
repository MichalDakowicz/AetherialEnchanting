package aetherial.enchant;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import aetherial.enchant.VeinFill.Cell;

/**
 * Whether a log is part of a real tree, and which logs and leaves that tree is.
 *
 * <p>The check the user asked for in capitals: <i>"ACTUAL TREE CHECK so it doesn't accidentally mine your whole
 * house"</i>. A cluster of connected logs is a tree only if it is <b>not enormous</b> and it <b>touches natural
 * leaves</b>. Both halves matter, because each catches what the other lets through:
 *
 * <ul>
 *   <li><b>Natural leaves, at least {@link #MIN_LEAVES} of them.</b> A leaf a player placed is persistent, and
 *       the caller reports it as not natural, so a cabin of logs with leaf decoration has none that count. Three
 *       rather than one so a single leaf block left on a log by accident, or a hedge that brushed a wall, is not
 *       a forest.</li>
 *   <li><b>Fewer than 256 logs.</b> A wall of logs with leaves growing against it is a tree by the
 *       first rule, so a bounded cluster is an additional guard against following a tree into a large build.
 *       Neither rule proves a log's origin: a small build touching natural foliage can still qualify. The
 *       cluster is measured before anything is broken, and an oversized one is refused whole rather than
 *       trimmed, because half a fell is the surprise this check exists to prevent.</li>
 * </ul>
 *
 * <p>Logs connect through all twenty-six neighbours, as {@link VeinFill} does, because a branch leaves a trunk on a
 * diagonal and a face-only walk would fell the trunk and leave the branches standing. Only logs the caller says
 * belong count, which is how the game side limits a fell to the same kind of log as the one struck.
 *
 * <p>Game-free and unit-tested: this is a graph walk with two refusal rules, and every edge of it is a rule
 * somebody will want to change.
 */
public final class TimberTree {
    /**
     * The most logs a tree may have. A provisional safety bound from the draft, not another level benefit;
     * an oversized cluster is refused whole rather than silently trimming it to fit.
     */
    public static final int MAX_LOGS = 255;

    /** The fewest distinct natural leaves that must touch the logs, chosen by the user. */
    public static final int MIN_LEAVES = 3;

    /** The six face neighbours, which is what "touching" means for a leaf. */
    private static final int[][] FACES = {
        {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
    };

    /** What the walk asks the world. Cells, not positions, so this class stays game-free. */
    public interface Terrain {
        /** Whether this cell holds a log of the kind that counts as part of the tree. */
        boolean isLog(Cell cell);

        /** Whether this cell holds a leaf the world generated, as opposed to one a player placed. */
        boolean isNaturalLeaf(Cell cell);
    }

    /**
     * A tree that passed the check.
     *
     * @param logs   every log, the origin first and the rest nearest-first, so a tool that breaks part-way
     *               through has done the part around where the player was cutting
     * @param leaves the natural leaves touching those logs
     */
    public record Tree(List<Cell> logs, Set<Cell> leaves) {}

    private TimberTree() {}

    /** The tree the origin log belongs to, or empty when it is not one. */
    public static Optional<Tree> scan(Cell origin, Terrain terrain) {
        if (!terrain.isLog(origin)) {
            return Optional.empty();
        }
        List<Cell> logs = new ArrayList<>();
        Set<Cell> seen = new HashSet<>();
        Deque<Cell> queue = new ArrayDeque<>();
        seen.add(origin);
        queue.add(origin);
        logs.add(origin);

        while (!queue.isEmpty()) {
            Cell cell = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        Cell next = cell.offset(dx, dy, dz);
                        // Marked seen whether or not it is a log, so a block is asked about once rather than
                        // once per neighbour that touches it.
                        if (!seen.add(next) || !terrain.isLog(next)) {
                            continue;
                        }
                        if (logs.size() >= MAX_LOGS) {
                            return Optional.empty();
                        }
                        logs.add(next);
                        queue.add(next);
                    }
                }
            }
        }

        Set<Cell> leaves = new LinkedHashSet<>();
        for (Cell log : logs) {
            for (int[] face : FACES) {
                Cell next = log.offset(face[0], face[1], face[2]);
                if (terrain.isNaturalLeaf(next)) {
                    leaves.add(next);
                }
            }
        }
        if (leaves.size() < MIN_LEAVES) {
            return Optional.empty();
        }
        return Optional.of(new Tree(List.copyOf(logs), leaves));
    }

    /**
     * The canopy: every natural leaf reachable from the touching leaves through other natural leaves, face to
     * face, at most {@code cap} of them.
     *
     * <p>This is what fast decay works on. A leaf decays when the log that held it up is gone, and the foliage
     * of a tree is one connected mass, so a walk from the leaves at the trunk reaches all of it without scanning
     * a box around the tree — and without ever wandering into a neighbouring tree's leaves unless they touch.
     * Those are safe to visit: a leaf still held up by another tree does not decay, which the game decides.
     */
    public static Set<Cell> foliage(Set<Cell> touching, Terrain terrain, int cap) {
        Set<Cell> found = new LinkedHashSet<>();
        Deque<Cell> queue = new ArrayDeque<>();
        for (Cell leaf : touching) {
            if (found.size() >= cap) {
                break;
            }
            found.add(leaf);
            queue.add(leaf);
        }

        while (!queue.isEmpty() && found.size() < cap) {
            Cell cell = queue.poll();
            for (int[] face : FACES) {
                Cell next = cell.offset(face[0], face[1], face[2]);
                if (found.size() >= cap) {
                    break;
                }
                if (!found.contains(next) && terrain.isNaturalLeaf(next)) {
                    found.add(next);
                    queue.add(next);
                }
            }
        }
        return found;
    }
}
