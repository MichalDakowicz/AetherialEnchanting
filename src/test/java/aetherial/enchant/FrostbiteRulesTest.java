package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FrostbiteRulesTest {
    @Test
    void tierAndRollBoundaries() {
        assertEquals(0.0, FrostbiteRules.slowFraction(0, 0.15, 0.25, 0.35));
        assertEquals(0.15, FrostbiteRules.slowFraction(1, 0.15, 0.25, 0.35));
        assertEquals(0.25, FrostbiteRules.slowFraction(2, 0.15, 0.25, 0.35));
        assertEquals(0.35, FrostbiteRules.slowFraction(3, 0.15, 0.25, 0.35));
        assertFalse(FrostbiteRules.freezes(2, false, 0.10, 0.0));
        assertFalse(FrostbiteRules.freezes(3, true, 0.10, 0.0));
        assertTrue(FrostbiteRules.freezes(3, false, 0.10, 0.099));
        assertFalse(FrostbiteRules.freezes(3, false, 0.10, 0.10));
    }

    @Test
    void expiryAndShardEdge() {
        assertTrue(FrostbiteRules.active(39, 40));
        assertFalse(FrostbiteRules.active(40, 40));
        assertTrue(FrostbiteRules.inShardRange(9.0, 3.0));
        assertFalse(FrostbiteRules.inShardRange(9.01, 3.0));
    }
}
