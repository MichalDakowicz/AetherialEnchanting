package aetherial.essence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The essence bank's arithmetic, tested without a game.
 *
 * <p>Two of these cases are the reason the class exists at all rather than an {@code int} on the attachment:
 * <b>a refused payment must take nothing</b>, and <b>a bank near the type's limit must stop growing rather than
 * wrap</b>. Both are silent in play — the first performs a free ritual, the second empties a bank through the
 * compact constructor's clamp — and neither is something a player could report accurately.
 *
 * <p>No number here is a balance figure. What essence costs and what it is earned from are still open
 * (still-open 5 and 28); these are the rules those numbers will have to obey whatever they turn out to be.
 */
class EssenceTest {
    @Nested
    @DisplayName("construction")
    class Construction {
        @Test
        @DisplayName("a negative balance clamps to empty rather than throwing")
        void negativeClampsToEmpty() {
            // What a hand-edited save or a command looks like. Something is about to draw it; throwing is worse.
            assertEquals(Essence.EMPTY, new Essence(-50));
        }

        @Test
        @DisplayName("empty is empty and nothing else is")
        void emptyIsEmpty() {
            assertTrue(Essence.EMPTY.isEmpty());
            assertFalse(new Essence(1).isEmpty());
        }
    }

    @Nested
    @DisplayName("gaining")
    class Gaining {
        @Test
        @DisplayName("adds to the bank")
        void adds() {
            assertEquals(new Essence(30), new Essence(10).gain(20));
        }

        @Test
        @DisplayName("a non-positive gain changes nothing")
        void nonPositiveGainIsInert() {
            assertEquals(new Essence(10), new Essence(10).gain(0));
            assertEquals(new Essence(10), new Essence(10).gain(-5));
        }

        @Test
        @DisplayName("saturates at the type's limit instead of wrapping negative")
        void saturatesRatherThanWrapping() {
            // The case this class exists for. Plain + wraps to a negative, the compact constructor clamps that
            // to zero, and the player's whole bank is gone with no error anywhere. Stopping is survivable.
            Essence nearlyFull = new Essence(Integer.MAX_VALUE - 5);
            assertEquals(new Essence(Integer.MAX_VALUE), nearlyFull.gain(1000));
            assertEquals(new Essence(Integer.MAX_VALUE), new Essence(Integer.MAX_VALUE).gain(Integer.MAX_VALUE));
        }
    }

    @Nested
    @DisplayName("spending")
    class Spending {
        @Test
        @DisplayName("pays a cost in full")
        void paysInFull() {
            assertEquals(Optional.of(new Essence(70)), new Essence(100).spend(30));
        }

        @Test
        @DisplayName("spending the exact balance succeeds and empties it")
        void exactBalanceSucceeds() {
            // The off-by-one that would make the last affordable ritual unaffordable. canAfford uses >=.
            assertEquals(Optional.of(Essence.EMPTY), new Essence(30).spend(30));
            assertTrue(new Essence(30).canAfford(30));
        }

        @Test
        @DisplayName("refuses a cost it cannot cover, and takes nothing")
        void refusesRatherThanClamping() {
            // The difference from Integrity.spend, which clamps at zero. A price is paid or the ritual does not
            // happen; there is no such thing as a half-paid extraction.
            assertEquals(Optional.empty(), new Essence(10).spend(30));
            assertFalse(new Essence(10).canAfford(30));
        }

        @Test
        @DisplayName("a free operation succeeds on an empty bank")
        void freeOperationSucceeds() {
            // Several costs are still-open 28, so an unpriced operation charges zero rather than being refused.
            assertEquals(Optional.of(Essence.EMPTY), Essence.EMPTY.spend(0));
            assertTrue(Essence.EMPTY.canAfford(0));
        }
    }
}
