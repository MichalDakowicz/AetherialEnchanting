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

        @Test
        @DisplayName("doubles with every level: 8, 16, 32 for the three it ships with")
        void doublesPerLevel() {
            assertEquals(8, UtilityPowers.veinLimit(1));
            assertEquals(16, UtilityPowers.veinLimit(2));
            assertEquals(32, UtilityPowers.veinLimit(3));
        }

        @Test
        @DisplayName("keeps doubling for a level a command granted, rather than flattening at the ceiling")
        void keepsDoublingPastTheShippedRange() {
            // The enchantment ships three levels and files no ceiling, so anything higher arrives by command
            // or datapack. It should still follow the rule rather than quietly stop at the top of the range.
            assertEquals(64, UtilityPowers.veinLimit(4));
            assertEquals(128, UtilityPowers.veinLimit(5));
            assertEquals(1024, UtilityPowers.veinLimit(8));
        }

        @Test
        @DisplayName("never overflows, however absurd the level")
        void neverOverflows() {
            // A left shift of 32 or more is undefined in Java rather than merely large, so an uncapped
            // 2^(level+2) at level 30 would come back negative -- and a negative limit means VeinFill returns
            // nothing, which would read as the enchantment silently breaking at high levels.
            for (int level = 1; level < 1000; level++) {
                int limit = UtilityPowers.veinLimit(level);
                assertTrue(limit > 0, "level " + level + " gave a limit of " + limit);
                assertTrue(limit <= 1 << UtilityPowers.VEIN_MAX_EXPONENT,
                    "level " + level + " asked for " + limit + " blocks in one swing");
            }
        }

        @Test
        @DisplayName("gives an absurd level the cap, not a small number")
        void survivesTheExtreme() {
            // This case first passed for the wrong reason, which is why it now asserts the value rather than
            // the sign. level + 2 overflows int near MAX_VALUE, Math.min passes the negative straight through,
            // and Java masks a negative shift distance to its low five bits -- so the old clamp returned 2 for
            // Integer.MAX_VALUE and sailed past an assertion that only checked "> 0". The enchantment got
            // weaker the more absurd the level.
            int cap = 1 << UtilityPowers.VEIN_MAX_EXPONENT;
            assertEquals(cap, UtilityPowers.veinLimit(Integer.MAX_VALUE));
            assertEquals(cap, UtilityPowers.veinLimit(Integer.MAX_VALUE - 1));
            assertEquals(cap, UtilityPowers.veinLimit(1000));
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
