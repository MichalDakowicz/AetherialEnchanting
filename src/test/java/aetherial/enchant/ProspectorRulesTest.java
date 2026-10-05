package aetherial.enchant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProspectorRulesTest {
    @Test void tierChanceHasStrictBoundary() {
        assertFalse(ProspectorRules.activates(0, 0));
        for (int rank = 1; rank <= 3; rank++) {
            double threshold = rank * 5 / 100.0;
            assertEquals(threshold, ProspectorRules.chance(rank));
            assertTrue(ProspectorRules.activates(rank, Math.nextDown(threshold)));
            assertFalse(ProspectorRules.activates(rank, threshold));
        }
    }

    @Test void revealExpiresAtBoundary() {
        assertTrue(ProspectorRules.active(159, 160));
        assertFalse(ProspectorRules.active(160, 160));
        assertFalse(ProspectorRules.active(161, 160));
    }
}
