package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PullbackPowerTest {
    @Test
    void hudReadinessMatchesTheShotCurve() {
        assertEquals(0.0F, PullbackPower.overdrawProgress(19.9F), 0.0001F);
        assertEquals(0.0F, PullbackPower.overdrawProgress(20.0F), 0.0001F);
        assertEquals(0.5F, PullbackPower.overdrawProgress(30.0F), 0.0001F);
        assertEquals(1.0F, PullbackPower.overdrawProgress(40.0F), 0.0001F);
        assertEquals(1.0F, PullbackPower.overdrawProgress(60.0F), 0.0001F);
    }

    @Test
    void startsOnlyAfterVanillaFullDraw() {
        assertEquals(1.0F, PullbackPower.multiplier(3, 19), 0.0001F);
        assertEquals(1.0F, PullbackPower.multiplier(3, 20), 0.0001F);
        assertEquals(1.3F, PullbackPower.multiplier(3, 30), 0.0001F);
    }

    @Test
    void reachesTwentyPercentSpeedPerLevelInOneExtraSecond() {
        assertEquals(1.2F, PullbackPower.multiplier(1, 40), 0.0001F);
        assertEquals(1.4F, PullbackPower.multiplier(2, 40), 0.0001F);
        assertEquals(1.6F, PullbackPower.multiplier(3, 40), 0.0001F);
        assertEquals(1.6F, PullbackPower.multiplier(3, 100), 0.0001F);
    }

    @Test
    void damageUsesTheOldTenPercentPerLevelCurve() {
        assertEquals(1.0F, PullbackPower.damageVelocityScale(3, 20), 0.0001F);
        assertEquals(1.15F, PullbackPower.multiplier(3, 30)
            * PullbackPower.damageVelocityScale(3, 30), 0.0001F);
        assertEquals(1.1F, PullbackPower.multiplier(1, 40)
            * PullbackPower.damageVelocityScale(1, 40), 0.0001F);
        assertEquals(1.2F, PullbackPower.multiplier(2, 40)
            * PullbackPower.damageVelocityScale(2, 40), 0.0001F);
        assertEquals(1.3F, PullbackPower.multiplier(3, 40)
            * PullbackPower.damageVelocityScale(3, 40), 0.0001F);
    }

    @Test
    void absenceAndOutOfRangeLevelsCannotChangeTheShotBeyondTheDefinedCap() {
        assertEquals(1.0F, PullbackPower.multiplier(0, 40), 0.0001F);
        assertEquals(1.0F, PullbackPower.multiplier(-1, 40), 0.0001F);
        assertEquals(1.6F, PullbackPower.multiplier(4, 40), 0.0001F);
        assertEquals(1.3F, PullbackPower.multiplier(4, 40)
            * PullbackPower.damageVelocityScale(4, 40), 0.0001F);
    }
}
