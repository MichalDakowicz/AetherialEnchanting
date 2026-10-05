package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LightningStrikeRulesTest {
    @Test
    void fiveSecondsExactly() {
        assertFalse(LightningStrikeRules.ready(119, 20));
        assertTrue(LightningStrikeRules.ready(120, 20));
    }

    @Test
    void aClockResetDoesNotLockOutThePlayer() {
        assertTrue(LightningStrikeRules.ready(5, 200));
    }
}
