package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DoubleHookChanceTest {
    @Test
    void chanceGainsTenPointsPerLevelWithoutExceedingThirdLevel() {
        assertEquals(0.0F, DoubleHookChance.chance(0), 0.00001F);
        assertEquals(0.1F, DoubleHookChance.chance(1), 0.00001F);
        assertEquals(0.2F, DoubleHookChance.chance(2), 0.00001F);
        assertEquals(0.3F, DoubleHookChance.chance(3), 0.00001F);
        assertEquals(0.3F, DoubleHookChance.chance(4), 0.00001F);
    }
}
