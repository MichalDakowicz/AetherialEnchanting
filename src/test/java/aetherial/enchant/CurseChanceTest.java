package aetherial.enchant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CurseChanceTest {
    @Test void slipperyHandsHasItsOwnQuarterChance() {
        assertTrue(CurseChance.triggers(0.1, CurseChance.SLIPPERY_HANDS));
        assertTrue(CurseChance.triggers(Math.nextDown(0.25), CurseChance.SLIPPERY_HANDS));
        assertFalse(CurseChance.triggers(0.25, CurseChance.SLIPPERY_HANDS));
        assertFalse(CurseChance.triggers(-0.1, CurseChance.SLIPPERY_HANDS));
        assertFalse(CurseChance.triggers(Double.NaN, CurseChance.SLIPPERY_HANDS));
        assertFalse(CurseChance.triggers(0.1));
    }

    @Test void chanceIsTenPercentWithStrictBoundary() {
        assertTrue(CurseChance.triggers(0.0));
        assertTrue(CurseChance.triggers(Math.nextDown(0.1)));
        assertFalse(CurseChance.triggers(0.1));
        assertFalse(CurseChance.triggers(1.0));
        assertFalse(CurseChance.triggers(-0.1));
        assertFalse(CurseChance.triggers(Double.NaN));
    }
}
