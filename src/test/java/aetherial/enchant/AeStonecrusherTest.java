package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AeStonecrusherTest {
    @Test
    void configuredLevelsScaleOnlyHardCorrectlyMinedBlocks() {
        assertEquals(16.0F, AeStonecrusher.adjustedSpeed(8.0F, 50.0F, true, 1, 2.0));
        assertEquals(24.0F, AeStonecrusher.adjustedSpeed(8.0F, 50.0F, true, 2, 3.0));
        assertEquals(32.0F, AeStonecrusher.adjustedSpeed(8.0F, 50.0F, true, 3, 4.0));
        assertEquals(20.0F, AeStonecrusher.adjustedSpeed(8.0F, 20.0F, true, 2, 2.5));
    }

    @Test
    void ordinaryIncorrectAndUnbreakableBlocksKeepTheirSpeed() {
        assertEquals(8.0F, AeStonecrusher.adjustedSpeed(8.0F, 19.99F, true, 3, 4.0));
        assertEquals(8.0F, AeStonecrusher.adjustedSpeed(8.0F, -1.0F, true, 3, 4.0));
        assertEquals(8.0F, AeStonecrusher.adjustedSpeed(8.0F, Float.NaN, true, 3, 4.0));
        assertEquals(8.0F, AeStonecrusher.adjustedSpeed(8.0F, 50.0F, false, 3, 4.0));
        assertEquals(8.0F, AeStonecrusher.adjustedSpeed(8.0F, 50.0F, true, 0, 4.0));
        assertEquals(8.0F, AeStonecrusher.adjustedSpeed(8.0F, 50.0F, true, 4, 4.0));
        assertEquals(8.0F, AeStonecrusher.adjustedSpeed(8.0F, 50.0F, true, 3, Double.NaN));
    }
}
