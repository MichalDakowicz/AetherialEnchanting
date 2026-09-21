package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Renewal's arithmetic, tested without a game.
 *
 * <p>The case this exists for is the one about not being able to pay: <b>a player who cannot cover a whole
 * point of integrity gets nothing</b>, rather than a free point or a fraction charged as a whole. Renewal is
 * Mending's analogue and Mending is free, so that is the rule most likely to be quietly relaxed by a later
 * edit — and relaxing it makes integrity repair itself for nothing as long as the player waits, which is the
 * mod's spine going slack. Everything else below is arithmetic.
 *
 * <p>The numbers themselves are provisional (still-open 16, and 22 for the cost), so nothing here asserts a
 * particular figure except where that figure is what is under test. The cases are written against
 * {@link RenewalRepair}'s own constants rather than against literals, so retuning them does not turn these
 * red.
 */
class RenewalRepairTest {
    /** Comfortably more essence than any case here can spend, so that the bank is never the binding limit. */
    private static final int RICH = 1_000_000;

    /** A pool deep enough that the item's room is never the binding limit either. */
    private static final int VERY_EMPTY = 1_000_000;

    @Nested
    @DisplayName("the repair clock")
    class Clock {
        @Test
        @DisplayName("fires on the interval and not between")
        void firesOnTheInterval() {
            assertTrue(RenewalRepair.isRepairTick(0));
            assertTrue(RenewalRepair.isRepairTick(RenewalRepair.INTERVAL_TICKS));
            assertTrue(RenewalRepair.isRepairTick(RenewalRepair.INTERVAL_TICKS * 7L));

            assertFalse(RenewalRepair.isRepairTick(1));
            assertFalse(RenewalRepair.isRepairTick(RenewalRepair.INTERVAL_TICKS - 1));
            assertFalse(RenewalRepair.isRepairTick(RenewalRepair.INTERVAL_TICKS + 1));
        }

        @Test
        @DisplayName("survives a negative game time instead of switching itself off")
        void survivesNegativeTime() {
            // A level's game time is only non-negative by convention -- /time set can go backwards, and a
            // world edited by hand can arrive at one. With a plain % the remainder would be negative, never
            // equal zero, and Renewal would stop working with nothing logged anywhere.
            assertTrue(RenewalRepair.isRepairTick(-RenewalRepair.INTERVAL_TICKS));
            assertFalse(RenewalRepair.isRepairTick(-1));
        }
    }

    @Nested
    @DisplayName("a player who cannot pay")
    class CannotPay {
        @Test
        @DisplayName("gets nothing rather than a free point")
        void getsNothing() {
            assertEquals(0, RenewalRepair.pointsFor(1, VERY_EMPTY, 0));
        }

        @Test
        @DisplayName("gets nothing rather than a part-paid one")
        void getsNothingPartPaid() {
            // Only reachable when a point costs more than one essence, which it may well come to. Written
            // against the constant so that it starts being a real case the moment the cost is tuned up, and
            // asserts the floor rather than skipping itself while the cost is one.
            int lessThanOnePoint = RenewalRepair.ESSENCE_PER_POINT - 1;
            assertEquals(0, RenewalRepair.pointsFor(1, VERY_EMPTY, lessThanOnePoint));
        }

        @Test
        @DisplayName("is charged only for what came back")
        void chargedForWhatCameBack() {
            int affordable = RenewalRepair.ESSENCE_PER_POINT * 2;
            int points = RenewalRepair.pointsFor(99, VERY_EMPTY, affordable);

            assertEquals(2, points);
            assertEquals(affordable, RenewalRepair.essenceFor(points));
        }
    }

    @Nested
    @DisplayName("an item with nothing to repair")
    class NothingToRepair {
        @Test
        @DisplayName("restores nothing and therefore costs nothing")
        void costsNothing() {
            // The half that matters is the cost. A full pool restoring zero is obvious; a full pool that
            // still charged for the tick would drain a player's bank into an item that is already whole, and
            // they would have no way to see where it went.
            int points = RenewalRepair.pointsFor(3, 0, RICH);

            assertEquals(0, points);
            assertEquals(0, RenewalRepair.essenceFor(points));
        }

        @Test
        @DisplayName("is not made worse by a nonsense pool")
        void nonsensePool() {
            assertEquals(0, RenewalRepair.pointsFor(3, -5, RICH));
        }
    }

    @Nested
    @DisplayName("an item without Renewal on it")
    class NotEnchanted {
        @Test
        @DisplayName("restores nothing, which is how a caller may ask about any item at all")
        void restoresNothing() {
            assertEquals(0, RenewalRepair.pointsFor(0, VERY_EMPTY, RICH));
            assertEquals(0, RenewalRepair.pointsFor(-1, VERY_EMPTY, RICH));
        }
    }

    @Nested
    @DisplayName("an ordinary repair tick")
    class Ordinary {
        @Test
        @DisplayName("restores the level's allowance when nothing else binds")
        void restoresTheAllowance() {
            for (int level = 1; level <= 3; level++) {
                assertEquals(level * RenewalRepair.POINTS_PER_LEVEL,
                    RenewalRepair.pointsFor(level, VERY_EMPTY, RICH));
            }
        }

        @Test
        @DisplayName("stops at what the item is missing rather than overfilling it")
        void stopsAtMissing() {
            // The caller adds this to the pool, and Integrity.refill clamps as well -- but a caller that
            // over-restored would have already charged the player for the points that clamped away.
            assertEquals(1, RenewalRepair.pointsFor(3, 1, RICH));
        }

        @Test
        @DisplayName("costs what it restored")
        void costsWhatItRestored() {
            int points = RenewalRepair.pointsFor(2, VERY_EMPTY, RICH);
            assertEquals(points * RenewalRepair.ESSENCE_PER_POINT, RenewalRepair.essenceFor(points));
        }
    }
}
