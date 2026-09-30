package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import aetherial.enchant.TimberTree.Tree;
import aetherial.enchant.VeinFill.Cell;

/**
 * The tree check, without a world.
 *
 * <p>Every case here is a way to fell something that is not a tree, or to fail to fell one that is. The first
 * kind is the one the user shouted about, so it is most of the file.
 */
class TimberTreeTest {
    private static final Cell BASE = new Cell(0, 0, 0);

    /** A world made of exactly the logs and leaves given. */
    private record World(Set<Cell> logs, Set<Cell> leaves) implements TimberTree.Terrain {
        @Override
        public boolean isLog(Cell cell) {
            return this.logs.contains(cell);
        }

        @Override
        public boolean isNaturalLeaf(Cell cell) {
            return this.leaves.contains(cell);
        }
    }

    /** A straight trunk of the given height. */
    private static Set<Cell> trunk(int height) {
        Set<Cell> logs = new HashSet<>();
        for (int y = 0; y < height; y++) {
            logs.add(new Cell(0, y, 0));
        }
        return logs;
    }

    /** A ring of leaves around the top log: four face neighbours, comfortably over the minimum. */
    private static Set<Cell> crown(int topY) {
        Set<Cell> leaves = new HashSet<>();
        leaves.add(new Cell(1, topY, 0));
        leaves.add(new Cell(-1, topY, 0));
        leaves.add(new Cell(0, topY, 1));
        leaves.add(new Cell(0, topY, -1));
        return leaves;
    }

    @Test
    @DisplayName("a trunk with a crown of natural leaves is a tree, origin first")
    void anOrdinaryTree() {
        Optional<Tree> tree = TimberTree.scan(new Cell(0, 2, 0), new World(trunk(6), crown(5)));

        assertTrue(tree.isPresent());
        assertEquals(6, tree.get().logs().size());
        assertEquals(new Cell(0, 2, 0), tree.get().logs().get(0));
        assertEquals(4, tree.get().leaves().size());
    }

    @Test
    @DisplayName("any log of the trunk finds the same tree")
    void anyLogWillDo() {
        World world = new World(trunk(6), crown(5));
        for (int y = 0; y < 6; y++) {
            assertEquals(6, TimberTree.scan(new Cell(0, y, 0), world).orElseThrow().logs().size());
        }
    }

    @Test
    @DisplayName("logs with no leaves are a house, not a tree")
    void logsAloneAreNotATree() {
        assertTrue(TimberTree.scan(BASE, new World(trunk(6), Set.of())).isEmpty());
    }

    @Test
    @DisplayName("an empty origin beside a tree cannot start a scan")
    void originMustBeALog() {
        assertTrue(TimberTree.scan(BASE.offset(1, 0, 0), new World(trunk(6), crown(5))).isEmpty());
    }

    @Test
    @DisplayName("two natural leaves are not enough and three are")
    void theMinimumIsThree() {
        Set<Cell> two = new HashSet<>(Set.of(new Cell(1, 5, 0), new Cell(-1, 5, 0)));
        assertTrue(TimberTree.scan(BASE, new World(trunk(6), two)).isEmpty());

        Set<Cell> three = new HashSet<>(two);
        three.add(new Cell(0, 5, 1));
        assertTrue(TimberTree.scan(BASE, new World(trunk(6), three)).isPresent());
    }

    @Test
    @DisplayName("a leaf that only touches at a corner is not touching")
    void cornersDoNotTouch() {
        Set<Cell> corners = Set.of(new Cell(1, 5, 1), new Cell(-1, 5, 1), new Cell(1, 5, -1));
        assertTrue(TimberTree.scan(BASE, new World(trunk(6), corners)).isEmpty());
    }

    @Test
    @DisplayName("a cluster of 255 logs passes and 256 is refused whole")
    void theLogLimit() {
        Set<Cell> line = new HashSet<>();
        for (int y = 0; y < 255; y++) {
            line.add(new Cell(0, y, 0));
        }
        assertTrue(TimberTree.scan(BASE, new World(line, crown(254))).isPresent());

        line.add(new Cell(0, 255, 0));
        // Refused, not trimmed: half a fell is the surprise the check exists to prevent.
        assertTrue(TimberTree.scan(BASE, new World(line, crown(254))).isEmpty());
    }

    @Test
    @DisplayName("a branch on a diagonal is part of the tree")
    void diagonalBranches() {
        Set<Cell> logs = trunk(6);
        logs.add(new Cell(1, 5, 1));
        Tree tree = TimberTree.scan(BASE, new World(logs, crown(4))).orElseThrow();

        assertTrue(tree.logs().contains(new Cell(1, 5, 1)));
    }

    @Test
    @DisplayName("logs come nearest the origin first")
    void nearestFirst() {
        Tree tree = TimberTree.scan(new Cell(0, 3, 0), new World(trunk(8), crown(7))).orElseThrow();

        int previous = 0;
        for (Cell log : tree.logs()) {
            int distance = Math.abs(log.y() - 3);
            assertTrue(distance >= previous, "out of order at " + log);
            previous = distance;
        }
    }

    @Test
    @DisplayName("the canopy is every leaf reachable from the touching leaves, and stops at the cap")
    void foliageWalk() {
        Set<Cell> leaves = new HashSet<>();
        for (int x = 1; x <= 5; x++) {
            leaves.add(new Cell(x, 5, 0));
        }
        leaves.add(new Cell(-3, 5, 0)); // not connected to anything touching the trunk
        World world = new World(trunk(6), leaves);

        Set<Cell> canopy = TimberTree.foliage(Set.of(new Cell(1, 5, 0)), world, 100);
        assertEquals(5, canopy.size());
        assertFalse(canopy.contains(new Cell(-3, 5, 0)));

        assertEquals(3, TimberTree.foliage(Set.of(new Cell(1, 5, 0)), world, 3).size());
    }
}
