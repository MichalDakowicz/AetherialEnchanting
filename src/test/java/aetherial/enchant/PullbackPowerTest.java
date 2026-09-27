package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PullbackPowerTest {
    @Test
    void startsOnlyAfterVanillaFullDraw() {
        assertEquals(1.0F, PullbackPower.multiplier(3, 19), 0.0001F);
        assertEquals(1.0F, PullbackPower.multiplier(3, 20), 0.0001F);
        assertEquals(1.15F, PullbackPower.multiplier(3, 30), 0.0001F);
    }

    @Test
    void reachesTenPercentPerLevelInOneExtraSecond() {
        assertEquals(1.1F, PullbackPower.multiplier(1, 40), 0.0001F);
        assertEquals(1.2F, PullbackPower.multiplier(2, 40), 0.0001F);
        assertEquals(1.3F, PullbackPower.multiplier(3, 40), 0.0001F);
        assertEquals(1.3F, PullbackPower.multiplier(3, 100), 0.0001F);
    }

    @Test
    void absenceAndOutOfRangeLevelsCannotChangeTheShotBeyondTheDefinedCap() {
        assertEquals(1.0F, PullbackPower.multiplier(0, 40), 0.0001F);
        assertEquals(1.0F, PullbackPower.multiplier(-1, 40), 0.0001F);
        assertEquals(1.3F, PullbackPower.multiplier(4, 40), 0.0001F);
    }
}
