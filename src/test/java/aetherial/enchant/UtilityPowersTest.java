package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The utility powers' arithmetic, without a game.
 *
 * <p>Both numbers here are provisional, so almost nothing asserts a figure. What is asserted are the rules the
 * rest of the mod is entitled to rely on when they are retuned — and in Soulbound's case one rule that is not a
 * tuning matter at all: the item must never come back broken.
 */
class UtilityPowersTest {
    @Nested
    @DisplayName("the vein limit")
    class VeinLimit {
        @Test
        @DisplayName("is nothing at all without the enchantment")
        void zeroWithoutTheEnchantment() {
            assertEquals(0, UtilityPowers.veinLimit(0));
            assertEquals(0, UtilityPowers.veinLimit(-1));
        }

        @Test
        @DisplayName("never shrinks as the level rises")
        void risesWithLevel() {
            for (int level = 1; level < 10; level++) {
                assertTrue(UtilityPowers.veinLimit(level + 1) >= UtilityPowers.veinLimit(level),
                    "level " + (level + 1) + " reached less far than level " + level);
            }
        }

        @Test
        @DisplayName("gives a first level something to do")
        void firstLevelReaches() {
            assertTrue(UtilityPowers.veinLimit(1) > 0);
        }
    }

    @Nested
    @DisplayName("a spent Soulbound item")
    class Spent {
        @Test
        @DisplayName("never comes back broken, at any durability")
        void neverBreaks() {
            // The rule that is not a tuning matter. Section 7's table has no row that leaves a player worse off
            // for having owned an enchantment, and an item destroyed by the thing that promised to save it
            // would be exactly that. Swept rather than spot-checked because the share is provisional and a
            // future value of 1.0 would otherwise pass every single-value test.
            for (int max = 1; max <= 2032; max++) {
                int damage = UtilityPowers.soulboundDamage(max);
                assertTrue(damage < max, "an item with " + max + " durability came back destroyed");
                assertTrue(damage >= 0, "an item with " + max + " durability came back repaired");
            }
        }

        @Test
        @DisplayName("takes nothing from an item that has no durability bar")
        void ignoresIndestructibles() {
            // A book, a totem, an ingot. The zero-integrity half is the whole of what happens to those.
            assertEquals(0, UtilityPowers.soulboundDamage(0));
            assertEquals(0, UtilityPowers.soulboundDamage(-1));
        }

        @Test
        @DisplayName("is severely damaged rather than scratched")
        void isSevere() {
            // Loose on purpose: the share is provisional, but "most of the bar" is the point of the rule and a
            // future tuning pass that made it a scratch would have changed the design rather than the number.
            int max = 1561;
            assertTrue(UtilityPowers.soulboundDamage(max) > max / 2,
                "a backlash that took less than half the bar would not be felt");
        }
    }
}
