package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * What a grindstone pays, tested without a game.
 *
 * <p>The multipliers are provisional, so the cases are written against {@link GrindstoneXp#BASE_MULTIPLIER} and
 * {@link GrindstoneXp#AETHERIAL_MULTIPLIER} rather than against 2.5 and 4.0: retuning them must not turn these
 * red. What is asserted is the <i>shape</i> — the split at the cap, the absence of a cliff there, and the
 * cases where a ratio would divide by nothing — and the two ordering facts the request stated: every strip pays
 * more than vanilla, and the aetherial kinds pay more than that.
 */
class GrindstoneXpTest {
    private static final double EPSILON = 1e-9;

    @Test
    @DisplayName("the request's ordering: ordinary beats vanilla, aetherial beats ordinary")
    void orderingOfTheRates() {
        assertTrue(GrindstoneXp.BASE_MULTIPLIER > 1.0, "a grindstone that pays no more than vanilla is not a change");
        assertTrue(GrindstoneXp.AETHERIAL_MULTIPLIER > GrindstoneXp.BASE_MULTIPLIER,
            "over-cap and aetherial were asked to pay even more than the ordinary rate");
    }

    @Nested
    @DisplayName("an ordinary enchantment at or below its vanilla cap")
    class Ordinary {
        @Test
        @DisplayName("is paid entirely at the base rate")
        void baseRateThroughout() {
            // Level equals cap, so the cost at the cap is the cost: there is no past-cap share to price.
            assertEquals(45 * GrindstoneXp.BASE_MULTIPLIER, GrindstoneXp.weightedCost(45, 45, false), EPSILON);
        }

        @Test
        @DisplayName("costing nothing contributes nothing")
        void freeIsFree() {
            assertEquals(0.0, GrindstoneXp.weightedCost(0, 0, false), EPSILON);
        }
    }

    @Nested
    @DisplayName("an ordinary enchantment past its vanilla cap")
    class PastCap {
        @Test
        @DisplayName("pays the capped part at the base rate and only the borrowed part at the higher one")
        void splitsAtTheCap() {
            // Sharpness V is 45 to roll and VII is 67: the two borrowed levels are the 22 above the cap's cost.
            double expected = 45 * GrindstoneXp.BASE_MULTIPLIER + 22 * GrindstoneXp.AETHERIAL_MULTIPLIER;
            assertEquals(expected, GrindstoneXp.weightedCost(67, 45, false), EPSILON);
        }

        @Test
        @DisplayName("has no cliff at the cap: the first borrowed level adds what it costs at the higher rate")
        void noCliffAtTheCap() {
            // The rejected design chose one multiplier by whether the level was over cap, which would have made
            // VI pay for the whole enchantment at the higher rate. Here it adds only its own step.
            double atCap = GrindstoneXp.weightedCost(45, 45, false);
            double oneOver = GrindstoneXp.weightedCost(56, 45, false);
            assertEquals(11 * GrindstoneXp.AETHERIAL_MULTIPLIER, oneOver - atCap, EPSILON);
        }

        @Test
        @DisplayName("never pays less than the same enchantment held at its cap")
        void monotonic() {
            double previous = GrindstoneXp.weightedCost(45, 45, false);
            for (int cost = 46; cost <= 120; cost++) {
                double now = GrindstoneXp.weightedCost(cost, 45, false);
                assertTrue(now >= previous, "cost " + cost + " paid " + now + " after " + previous);
                previous = now;
            }
        }

        @Test
        @DisplayName("a cost that shrinks with level is no past-cap share, not a negative one")
        void shrinkingCostIsNotNegative() {
            // A datapack can declare a per-level cost that falls: the level costs 40 where the cap cost 50. The
            // 40 is still ordinary, and the missing 10 must not be subtracted from what the item earned.
            assertEquals(40 * GrindstoneXp.BASE_MULTIPLIER, GrindstoneXp.weightedCost(40, 50, false), EPSILON);
        }
    }

    @Nested
    @DisplayName("an enchantment this mod added")
    class Own {
        @Test
        @DisplayName("is paid entirely at the aetherial rate, at any level")
        void aetherialThroughout() {
            assertEquals(34 * GrindstoneXp.AETHERIAL_MULTIPLIER, GrindstoneXp.weightedCost(34, 34, true), EPSILON);
            // Past its own maximum the split is irrelevant: there is no ordinary rate to charge it at.
            assertEquals(74 * GrindstoneXp.AETHERIAL_MULTIPLIER, GrindstoneXp.weightedCost(74, 34, true), EPSILON);
        }
    }

    @Nested
    @DisplayName("scaling vanilla's roll")
    class Scaling {
        @Test
        @DisplayName("an all-ordinary strip pays the base multiplier times vanilla's roll")
        void allOrdinary() {
            long vanilla = 100;
            double weighted = vanilla * GrindstoneXp.BASE_MULTIPLIER;
            assertEquals(Math.round(60 * GrindstoneXp.BASE_MULTIPLIER), GrindstoneXp.scale(60, vanilla, weighted));
        }

        @Test
        @DisplayName("an all-aetherial strip pays the aetherial multiplier times vanilla's roll")
        void allAetherial() {
            long vanilla = 100;
            double weighted = vanilla * GrindstoneXp.AETHERIAL_MULTIPLIER;
            assertEquals(Math.round(60 * GrindstoneXp.AETHERIAL_MULTIPLIER),
                GrindstoneXp.scale(60, vanilla, weighted));
        }

        @Test
        @DisplayName("a mix lands between the two rates")
        void mixLandsBetween() {
            // Half the cost ordinary, half aetherial: the blended rate must sit strictly between the two.
            double weighted = 50 * GrindstoneXp.BASE_MULTIPLIER + 50 * GrindstoneXp.AETHERIAL_MULTIPLIER;
            int mixed = GrindstoneXp.scale(1000, 100, weighted);
            assertTrue(mixed > GrindstoneXp.scale(1000, 100, 100 * GrindstoneXp.BASE_MULTIPLIER));
            assertTrue(mixed < GrindstoneXp.scale(1000, 100, 100 * GrindstoneXp.AETHERIAL_MULTIPLIER));
        }

        @Test
        @DisplayName("keeps vanilla's spread: a bigger roll stays bigger")
        void keepsTheSpread() {
            // Vanilla rolls between half the cost and all of it. Scaling must not flatten that into one number.
            double weighted = 100 * GrindstoneXp.BASE_MULTIPLIER;
            assertTrue(GrindstoneXp.scale(100, 100, weighted) > GrindstoneXp.scale(50, 100, weighted));
        }

        @Test
        @DisplayName("nothing to pay stays nothing")
        void nothingStaysNothing() {
            assertEquals(0, GrindstoneXp.scale(0, 100, 250.0));
        }

        @Test
        @DisplayName("inputs that cost nothing leave the roll alone rather than dividing by zero")
        void zeroCostIsUntouched() {
            // Curses only, or a plain item being repaired: vanilla pays 0 and the ratio would be 0 over 0.
            assertEquals(0, GrindstoneXp.scale(0, 0, 0.0));
            // Another mod can have set an amount on inputs we count as free; scaling by nothing must not zero it.
            assertEquals(17, GrindstoneXp.scale(17, 0, 0.0));
        }

        @Test
        @DisplayName("a negative amount is passed through, never turned into a payout")
        void negativeIsPassedThrough() {
            assertEquals(-1, GrindstoneXp.scale(-1, 100, 250.0));
        }

        @Test
        @DisplayName("saturates at int range instead of wrapping negative")
        void saturates() {
            // Enchantments can declare level 255, and the product of a large roll and a large ratio leaves int.
            assertEquals(Integer.MAX_VALUE, GrindstoneXp.scale(Integer.MAX_VALUE, 1, 1_000_000.0));
        }
    }
}
