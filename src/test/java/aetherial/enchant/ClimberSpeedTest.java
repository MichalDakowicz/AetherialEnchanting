package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ClimberSpeedTest {
    @Test
    void levelsHaveTheirSettledVerticalFactors() {
        assertEquals(1.0, ClimberSpeed.multiplier(0));
        assertEquals(1.5, ClimberSpeed.multiplier(1));
        assertEquals(2.0, ClimberSpeed.multiplier(2));
        assertEquals(1.0, ClimberSpeed.multiplier(3));
    }
}
