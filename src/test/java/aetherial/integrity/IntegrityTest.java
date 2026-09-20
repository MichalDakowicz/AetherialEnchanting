package aetherial.integrity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The integrity pool's arithmetic, tested without a game.
 *
 * <p>The cases worth having are the ones where a wrong answer is invisible until a player is looking at a
 * ruined item: spending past the bottom, refilling past the top, and a pool whose maximum changes underneath
 * it. The pool size itself is still-open question 22, so nothing here asserts a particular number — these are
 * the rules the numbers will have to obey whatever they turn out to be.
 */
class IntegrityTest {
    @Nested
    @DisplayName("construction")
    class Construction {
        @Test
        @DisplayName("a fresh pool is full")
        void freshPoolIsFull() {
            Integrity integrity = Integrity.full(40);
            assertEquals(40, integrity.current());
            assertEquals(40, integrity.max());
            assertTrue(integrity.isFull());
            assertFalse(integrity.isDepleted());
        }

        @Test
        @DisplayName("clamps a current above the maximum rather than throwing")
        void clampsCurrentAboveMax() {
            // This is what a hand-edited NBT or an item written before a rule changed looks like. Something is
            // trying to render it; throwing here would be the worse failure.
            assertEquals(new Integrity(10, 10), new Integrity(999, 10));
        }

        @Test
        @DisplayName("clamps a negative current and a negative maximum to zero")
        void clampsNegatives() {
            assertEquals(new Integrity(0, 0), new Integrity(-5, -5));
        }
    }

    @Nested
    @DisplayName("spend")
    class Spend {
        @Test
        @DisplayName("stops at zero instead of going into debt")
        void stopsAtZero() {
            // There is no debt to work off in the design -- an item at zero is hardly usable, never broken and
            // never dormant -- so a negative pool would be a number with nothing to mean.
            Integrity spent = Integrity.full(10).spend(25);
            assertEquals(0, spent.current());
            assertTrue(spent.isDepleted());
        }

        @Test
        @DisplayName("keeps the maximum, so a damaged pool still knows how big it is")
        void keepsMax() {
            assertEquals(10, Integrity.full(10).spend(7).max());
        }

        @Test
        @DisplayName("a negative amount restores nothing")
        void negativeSpendDoesNothing() {
            assertEquals(new Integrity(3, 10), new Integrity(3, 10).spend(-5));
        }
    }

    @Nested
    @DisplayName("refill")
    class Refill {
        @Test
        @DisplayName("stops at the maximum")
        void stopsAtMax() {
            assertEquals(Integrity.full(10), new Integrity(4, 10).refill(50));
        }

        @Test
        @DisplayName("missing() is what a full refill would restore")
        void missingIsTheRefillSize() {
            Integrity damaged = new Integrity(4, 10);
            assertEquals(6, damaged.missing());
            // The altar charges essence against this, so the two have to agree exactly or a player pays for
            // points they did not get.
            assertEquals(damaged.max(), damaged.refill(damaged.missing()).current());
        }

        @Test
        @DisplayName("a full pool is missing nothing")
        void fullPoolMissesNothing() {
            assertEquals(0, Integrity.full(10).missing());
        }
    }

    @Nested
    @DisplayName("withMax")
    class WithMax {
        @Test
        @DisplayName("widening the pool does not repair it")
        void wideningDoesNotRepair() {
            // Buying another over-cap level widens the pool; handing back the missing points as well would make
            // the altar's repair service free by accident.
            assertEquals(new Integrity(4, 20), new Integrity(4, 10).withMax(20));
        }

        @Test
        @DisplayName("narrowing the pool clamps what is in it")
        void narrowingClampsCurrent() {
            assertEquals(new Integrity(5, 5), Integrity.full(10).withMax(5));
        }
    }

    @Nested
    @DisplayName("fraction")
    class Fraction {
        @Test
        @DisplayName("reads as a proportion of the maximum")
        void readsAsAProportion() {
            assertEquals(0.5F, new Integrity(5, 10).fraction());
            assertEquals(1.0F, Integrity.full(10).fraction());
            assertEquals(0.0F, Integrity.full(10).spend(10).fraction());
        }

        @Test
        @DisplayName("a pool with no maximum reads as empty rather than dividing by zero")
        void noMaxReadsAsEmpty() {
            assertEquals(0.0F, new Integrity(0, 0).fraction());
        }
    }

    @Nested
    @DisplayName("barWidth")
    class BarWidth {
        private static final int BAR = 13;

        @Test
        @DisplayName("a full pool fills the bar")
        void fullPoolFillsTheBar() {
            assertEquals(BAR, Integrity.full(40).barWidth(BAR));
        }

        @Test
        @DisplayName("an empty pool draws nothing")
        void emptyPoolDrawsNothing() {
            assertEquals(0, Integrity.full(40).spend(40).barWidth(BAR));
        }

        @Test
        @DisplayName("a pool with one point left still draws a pixel")
        void onePointStillDrawsAPixel() {
            // Rounding would put this at zero and make a usable item look like a dead one. Zero integrity is
            // the state that carries a penalty, so it is the only thing allowed to draw as empty.
            assertEquals(1, new Integrity(1, 400).barWidth(BAR));
        }

        @Test
        @DisplayName("half a pool is about half a bar")
        void halfPoolIsHalfBar() {
            assertEquals(7, new Integrity(20, 40).barWidth(BAR));
        }

        @Test
        @DisplayName("never draws wider than the bar it was given")
        void neverOverflows() {
            assertEquals(5, Integrity.full(40).barWidth(5));
            assertEquals(0, Integrity.full(40).barWidth(0));
        }
    }
}
