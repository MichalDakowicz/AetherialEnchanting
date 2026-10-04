package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SiftingRulesTest {
    @Test
    void chancesUseStrictBoundaries() {
        assertEquals(0.15, SiftingRules.chance(1));
        assertEquals(0.30, SiftingRules.chance(2));
        assertEquals(0.45, SiftingRules.chance(3));
        assertNull(SiftingRules.bonus(0, 0.0, 0));
        assertNull(SiftingRules.bonus(1, 0.15, 0));
        assertNull(SiftingRules.bonus(2, 0.30, 0));
        assertNull(SiftingRules.bonus(3, 0.45, 0));
        assertEquals(SiftingRules.Bonus.CLAY_BALL, SiftingRules.bonus(1, 0.149999, 0));
        assertEquals(SiftingRules.Bonus.COPPER_NUGGET, SiftingRules.bonus(2, 0.299999, 4));
        assertEquals(SiftingRules.Bonus.GOLD_NUGGET, SiftingRules.bonus(3, 0.449999, 6));
    }

    @Test
    void equalPoolSlotsExpandOnlyAtApprovedLevels() {
        assertEquals(4, SiftingRules.poolSize(1));
        assertEquals(5, SiftingRules.poolSize(2));
        assertEquals(7, SiftingRules.poolSize(3));
        SiftingRules.Bonus[] all = SiftingRules.Bonus.values();
        for (int level = 1; level <= 3; level++) {
            for (int i = 0; i < SiftingRules.poolSize(level); i++) {
                assertEquals(all[i], SiftingRules.bonus(level, 0.0, i));
            }
        }
        assertThrows(IndexOutOfBoundsException.class, () -> SiftingRules.bonus(1, 0.0, 4));
    }
}
