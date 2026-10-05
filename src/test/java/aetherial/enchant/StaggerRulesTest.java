package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class StaggerRulesTest {
    @Test
    void approvedTiers() {
        assertEquals(0.15, StaggerRules.chance(1));
        assertEquals(0.25, StaggerRules.chance(2));
        assertEquals(0.35, StaggerRules.chance(3));
        assertEquals(0.25, StaggerRules.slow(1));
        assertEquals(0.40, StaggerRules.slow(2));
        assertEquals(0.55, StaggerRules.slow(3));
    }

    @Test
    void slowdownHoldsExactlyTheApprovedShareOfAttackTicks() {
        for (int level = 1; level <= 3; level++) {
            int held = 0;
            for (int tick = 0; tick < 60; tick++) {
                if (StaggerRules.hold(tick, StaggerRules.slow(level))) {
                    held++;
                }
            }
            assertEquals(switch (level) { case 1 -> 15; case 2 -> 24; default -> 33; }, held);
        }
        assertFalse(StaggerRules.hold(-1, 0.55));
        assertFalse(StaggerRules.hold(60, 0.55));
        assertTrue(StaggerRules.hold(0, 0.55));
    }

    @Test
    void brainCooldownOnlyIncludesHoldsBeforeEffectExpires() {
        assertEquals(44, StaggerRules.adjustedCooldown(20, 1000, 1000, 0.55));
        assertEquals(35, StaggerRules.adjustedCooldown(20, 1000, 1030, 0.55));
        assertEquals(22, StaggerRules.adjustedCooldown(20, 1000, 1055, 0.55));
        assertEquals(20, StaggerRules.adjustedCooldown(20, 1000, 1058, 0.55));
        assertEquals(20, StaggerRules.adjustedCooldown(20, 1000, 1060, 0.55));
    }

    @Test
    void halfRateGoalsKeepTheirApprovedShareInsteadOfAliasing() {
        for (int level = 1; level <= 3; level++) {
            int held = 0;
            for (int tick = 0; tick < 60; tick += 2) {
                if (StaggerRules.hold(tick, StaggerRules.slow(level), 2)) held++;
            }
            assertEquals(switch (level) { case 1 -> 8; case 2 -> 12; default -> 17; }, held);
        }
        assertFalse(StaggerRules.hold(60, 0.55, 2));
    }
}
