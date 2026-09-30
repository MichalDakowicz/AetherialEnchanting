package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Timber's odds, without a world.
 *
 * <p>The numbers are the user's (20 / 40 / 60 / 80 per cent, then certainty at the aetherial level V), so each
 * is pinned: a tuning edit should have to change a test on purpose. The edge that matters most is that
 * certainty is reachable only through the over-cap level.
 */
class TimberChanceTest {
    @Test
    @DisplayName("levels I to IV are 20, 40, 60 and 80 per cent")
    void baseRange() {
        assertEquals(0.2, TimberChance.chance(1), 1e-9);
        assertEquals(0.4, TimberChance.chance(2), 1e-9);
        assertEquals(0.6, TimberChance.chance(3), 1e-9);
        assertEquals(0.8, TimberChance.chance(4), 1e-9);
    }

    @Test
    @DisplayName("certainty is the aetherial level alone, so the base range never promises a fell")
    void certaintyIsOverCap() {
        assertEquals(1.0, TimberChance.chance(TimberChance.CEILING), 1e-9);
        for (int level = 1; level <= TimberChance.BASE_MAX_LEVEL; level++) {
            assertTrue(TimberChance.chance(level) < 1.0, "level " + level + " should not be certain");
        }
        assertEquals(TimberChance.BASE_MAX_LEVEL + 1, TimberChance.CEILING);
    }

    @Test
    @DisplayName("no enchantment never rolls, and a level past the ceiling is certainty rather than an error")
    void edges() {
        assertEquals(0.0, TimberChance.chance(0), 0.0);
        assertEquals(0.0, TimberChance.chance(-2), 0.0);
        assertEquals(1.0, TimberChance.chance(6), 0.0);
        assertEquals(1.0, TimberChance.chance(Integer.MAX_VALUE), 0.0);
    }

    @Test
    @DisplayName("the roll is strictly less-than: a certain chance always fells and a roll of 1.0 never does")
    void rollConvention() {
        assertTrue(TimberChance.fells(5, 0.9999999));
        assertFalse(TimberChance.fells(5, 1.0));
        assertFalse(TimberChance.fells(1, 0.2));
        assertTrue(TimberChance.fells(1, 0.199999));
        assertFalse(TimberChance.fells(0, 0.0));
    }
}
