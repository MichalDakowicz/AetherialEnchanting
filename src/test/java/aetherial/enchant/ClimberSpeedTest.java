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

    @Test
    void gazeChoosesDirectionAtInclusiveThirtyDegreeBoundary() {
        assertEquals(0.3, ClimberSpeed.verticalMove(-30.0F, 1, -0.15, false), 0.000000001);
        assertEquals(0.4, ClimberSpeed.verticalMove(-90.0F, 2, 0.0, false), 0.000000001);
        assertEquals(-0.225, ClimberSpeed.verticalMove(30.0F, 1, 0.2, false), 0.000000001);
        assertEquals(-0.3, ClimberSpeed.verticalMove(90.0F, 2, 0.0, false), 0.000000001);
    }

    @Test
    void neutralGazeAndUnequippedLevelsKeepVanillaMovement() {
        assertEquals(-0.15, ClimberSpeed.verticalMove(-29.9F, 2, -0.15, false));
        assertEquals(0.2, ClimberSpeed.verticalMove(29.9F, 2, 0.2, false));
        assertEquals(0.0, ClimberSpeed.verticalMove(0.0F, 2, 0.0, false));
        assertEquals(-0.15, ClimberSpeed.verticalMove(-90.0F, 0, -0.15, false));
    }

    @Test
    void sneakHoldsNonScaffoldingDescent() {
        assertEquals(0.0, ClimberSpeed.verticalMove(30.0F, 2, 0.0, true));
        assertEquals(-0.3, ClimberSpeed.verticalMove(30.0F, 2, 0.0, false));
    }
}
