package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The level arithmetic, tested without a game.
 *
 * <p>The cases worth having here are the boundaries, because every one of them is a place the mod could hand a
 * player a level that should not exist or refuse one that should. Sharpness (vanilla max 5) and Fire Aspect
 * (vanilla max 2) stand in for "a long ladder" and "a short one"; the short one matters because an off-by-one
 * that hides inside a five-level range is obvious in a two-level range.
 */
class OverCapTest {
    private static final int SHARPNESS_MAX = 5;
    private static final int FIRE_ASPECT_MAX = 2;

    @Nested
    @DisplayName("clampCeiling")
    class ClampCeiling {
        @Test
        @DisplayName("passes through a ceiling that sits above the vanilla maximum")
        void passesThroughAHigherCeiling() {
            assertEquals(8, OverCap.clampCeiling(8, SHARPNESS_MAX));
        }

        @Test
        @DisplayName("raises a ceiling below the vanilla maximum up to it, rather than taking levels away")
        void raisesALowerCeiling() {
            // Vanilla still grants Sharpness V through the enchanting table and this mod overrides nothing, so
            // a declared ceiling of 3 cannot mean what it says. Reading it as "no extension" is the only
            // reading that is true of the running game.
            assertEquals(SHARPNESS_MAX, OverCap.clampCeiling(3, SHARPNESS_MAX));
        }

        @Test
        @DisplayName("clamps to the storage limit, because nothing above it can be stored at all")
        void clampsToStorageLimit() {
            assertEquals(OverCap.ABSOLUTE_MAX, OverCap.clampCeiling(1000, SHARPNESS_MAX));
        }

        @Test
        @DisplayName("a ceiling equal to the vanilla maximum is left alone")
        void leavesAnEqualCeilingAlone() {
            assertEquals(SHARPNESS_MAX, OverCap.clampCeiling(SHARPNESS_MAX, SHARPNESS_MAX));
        }
    }

    @Nested
    @DisplayName("isOverCap")
    class IsOverCap {
        @Test
        @DisplayName("the vanilla maximum itself is not over cap")
        void maximumIsNotOverCap() {
            assertFalse(OverCap.isOverCap(SHARPNESS_MAX, SHARPNESS_MAX));
        }

        @Test
        @DisplayName("one past the vanilla maximum is over cap")
        void onePastIsOverCap() {
            assertTrue(OverCap.isOverCap(SHARPNESS_MAX + 1, SHARPNESS_MAX));
        }

        @Test
        @DisplayName("a level below the maximum is not over cap")
        void belowIsNotOverCap() {
            assertFalse(OverCap.isOverCap(1, SHARPNESS_MAX));
        }
    }

    @Nested
    @DisplayName("depthPastCap")
    class DepthPastCap {
        @Test
        @DisplayName("is zero at the cap, so nothing scales off a level vanilla would have granted")
        void zeroAtCap() {
            assertEquals(0, OverCap.depthPastCap(SHARPNESS_MAX, SHARPNESS_MAX));
        }

        @Test
        @DisplayName("is zero below the cap rather than negative")
        void zeroBelowCap() {
            // Backlash chance and the tooltip colour both scale off this number. A negative one would run them
            // backwards, which is the kind of bug that reads as "the mod makes low-level gear weird".
            assertEquals(0, OverCap.depthPastCap(1, SHARPNESS_MAX));
        }

        @Test
        @DisplayName("counts borrowed levels from one")
        void countsFromOne() {
            assertEquals(1, OverCap.depthPastCap(SHARPNESS_MAX + 1, SHARPNESS_MAX));
            assertEquals(3, OverCap.depthPastCap(SHARPNESS_MAX + 3, SHARPNESS_MAX));
        }
    }

    @Nested
    @DisplayName("isAltarEligible")
    class IsAltarEligible {
        @Test
        @DisplayName("refuses a level below the vanilla cap, which is the enchanting table's job")
        void refusesBelowCap() {
            assertFalse(OverCap.isAltarEligible(SHARPNESS_MAX - 1, SHARPNESS_MAX, 8));
        }

        @Test
        @DisplayName("accepts exactly at the vanilla cap, which is where the altar takes over")
        void acceptsAtCap() {
            assertTrue(OverCap.isAltarEligible(SHARPNESS_MAX, SHARPNESS_MAX, 8));
        }

        @Test
        @DisplayName("accepts a level already over cap while there is room left")
        void acceptsWhileRoomRemains() {
            assertTrue(OverCap.isAltarEligible(7, SHARPNESS_MAX, 8));
        }

        @Test
        @DisplayName("refuses at the ceiling, so the last level offered is the ceiling itself")
        void refusesAtCeiling() {
            assertFalse(OverCap.isAltarEligible(8, SHARPNESS_MAX, 8));
        }

        @Test
        @DisplayName("refuses when no extension was declared, even at the cap")
        void refusesWithoutAnExtension() {
            // An enchantment with no datapack entry gets its vanilla maximum as its ceiling, and this is what
            // makes that mean "not extendable" rather than "extendable by zero, but still offerable".
            assertFalse(OverCap.isAltarEligible(SHARPNESS_MAX, SHARPNESS_MAX, SHARPNESS_MAX));
        }

        @Test
        @DisplayName("holds on a short ladder too, where an off-by-one has nowhere to hide")
        void holdsOnAShortLadder() {
            assertFalse(OverCap.isAltarEligible(1, FIRE_ASPECT_MAX, 4));
            assertTrue(OverCap.isAltarEligible(2, FIRE_ASPECT_MAX, 4));
            assertTrue(OverCap.isAltarEligible(3, FIRE_ASPECT_MAX, 4));
            assertFalse(OverCap.isAltarEligible(4, FIRE_ASPECT_MAX, 4));
        }

        @Test
        @DisplayName("a ceiling past the storage limit still stops at the storage limit")
        void stopsAtStorageLimit() {
            assertFalse(OverCap.isAltarEligible(OverCap.ABSOLUTE_MAX, SHARPNESS_MAX, 1000));
            assertTrue(OverCap.isAltarEligible(OverCap.ABSOLUTE_MAX - 1, SHARPNESS_MAX, 1000));
        }
    }
}
