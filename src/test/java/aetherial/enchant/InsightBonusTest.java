package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InsightBonusTest {
    @Test
    void approvedRatesScaleOnlyExtraExperience() {
        assertEquals(0.25, InsightBonus.defaultRate(1));
        assertEquals(0.50, InsightBonus.defaultRate(2));
        assertEquals(0.75, InsightBonus.defaultRate(3));
        assertEquals(0.0, InsightBonus.defaultRate(4));
        assertEquals(3, InsightBonus.extraExperience(12, InsightBonus.defaultRate(1), 0.99));
        assertEquals(6, InsightBonus.extraExperience(12, InsightBonus.defaultRate(2), 0.99));
        assertEquals(9, InsightBonus.extraExperience(12, InsightBonus.defaultRate(3), 0.99));
    }

    @Test
    void fractionalBonusPaysAtItsExpectedRate() {
        assertEquals(2, InsightBonus.extraExperience(5, 0.25, 0.24));
        assertEquals(1, InsightBonus.extraExperience(5, 0.25, 0.25));
        assertEquals(0, InsightBonus.extraExperience(0, 0.75, 0.0));
    }

    @Test
    void chargeAndWeaponGateAreInclusiveAndBounded() {
        assertTrue(InsightBonus.qualifies(0.9F, 1, true, 1));
        assertFalse(InsightBonus.qualifies(Math.nextDown(0.9F), 1, true, 1));
        assertFalse(InsightBonus.qualifies(1.0F, 0, true, 1));
        assertFalse(InsightBonus.qualifies(1.0F, 4, true, 1));
        assertFalse(InsightBonus.qualifies(1.0F, 3, false, 1));
        assertFalse(InsightBonus.qualifies(1.0F, 3, true, 0));
    }
}
