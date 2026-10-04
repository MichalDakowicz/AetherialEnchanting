package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QuickstripperClusterTest {
    @Test
    void diagonalsConnectButOtherWoodDoesNotBridge() {
        var root = new QuickstripperCluster.Node(0, 0, 0);
        var diagonal = new QuickstripperCluster.Node(1, 1, 1);
        var beyondForeign = new QuickstripperCluster.Node(2, 2, 2);
        Set<QuickstripperCluster.Node> oak = Set.of(diagonal, beyondForeign);
        List<QuickstripperCluster.Node> result = QuickstripperCluster.select(root, 16, oak::contains);
        assertEquals(3, result.size());
        assertTrue(result.contains(diagonal));
        assertTrue(result.contains(beyondForeign));

        result = QuickstripperCluster.select(root, 16, Set.of(beyondForeign)::contains);
        assertEquals(List.of(root), result);
    }

    @Test
    void boundedEvenInLargeConnectedCluster() {
        var root = new QuickstripperCluster.Node(0, 0, 0);
        List<QuickstripperCluster.Node> result = QuickstripperCluster.select(root, 16, ignored -> true);
        assertEquals(16, result.size());
        assertEquals(16, new HashSet<>(result).size());
        assertFalse(QuickstripperCluster.select(root, 0, ignored -> true).contains(root));
    }
}
