package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AeShepherdRulesTest {
    @Test
    void bonusWoolUsesApprovedPerSheepChances() {
        assertEquals(0.20, AeShepherdRules.bonusChance(1));
        assertEquals(0.35, AeShepherdRules.bonusChance(2));
        assertEquals(0.50, AeShepherdRules.bonusChance(3));
        assertTrue(AeShepherdRules.bonusWool(2, 0.3499));
        assertFalse(AeShepherdRules.bonusWool(2, 0.35));
        assertFalse(AeShepherdRules.bonusWool(0, 0.0));
    }

    @Test
    void nearbyReachStartsAtTwoAndUsesEuclideanDistance() {
        assertEquals(0.0, AeShepherdRules.nearbyRadius(1));
        assertEquals(3.0, AeShepherdRules.nearbyRadius(2));
        assertEquals(5.0, AeShepherdRules.nearbyRadius(3));
        assertFalse(AeShepherdRules.inReach(1, 0.0));
        assertTrue(AeShepherdRules.inReach(2, 9.0));
        assertFalse(AeShepherdRules.inReach(2, 9.01));
        assertTrue(AeShepherdRules.inReach(3, 25.0));
        assertFalse(AeShepherdRules.inReach(3, 25.01));
    }

    @Test
    void bleedSpansTenSecondsAndTotalsFourHealth() {
        assertEquals(4, AeShepherdRules.BLEED_PULSES);
        assertEquals(50, AeShepherdRules.BLEED_INTERVAL_TICKS);
        assertEquals(1.0F, AeShepherdRules.BLEED_DAMAGE_PER_PULSE);
        assertEquals(200, AeShepherdRules.BLEED_PULSES * AeShepherdRules.BLEED_INTERVAL_TICKS);
        assertEquals(4.0F, AeShepherdRules.BLEED_PULSES * AeShepherdRules.BLEED_DAMAGE_PER_PULSE);
    }
}
