package aetherial.ritual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The instalment arithmetic, which is the whole of the refund rule.
 *
 * <p>Interrupting a ritual refunds only what was not yet used, and nothing in the mod actually refunds anything:
 * what was not yet used was never taken. So the property worth pinning is that the instalments a ritual pays at
 * its checkpoints add up to exactly its price — never more, which would overcharge a completed ritual, and never
 * less, which would make the last few ticks free.
 */
class RitualCostTest {
    private static final RitualCost PRICE = new RitualCost(137, 85, 9, 4, 2, 1);

    @Test
    @DisplayName("owes nothing at the commit and everything at the end")
    void endsAreExact() {
        assertEquals(RitualCost.FREE, PRICE.owedBy(0, 80));
        assertEquals(PRICE, PRICE.owedBy(80, 80));
        assertEquals(PRICE, PRICE.owedBy(500, 80));
    }

    @Test
    @DisplayName("instalments add up to the full price for every selected timing, including off-cadence deadlines")
    void instalmentsSumToThePrice() {
        for (RitualTiming timing : RitualTiming.values()) {
            RitualCost paid = RitualCost.FREE;
            for (long tick = 0; tick <= timing.workTicks(); tick++) {
                if (!timing.isCheckpoint(tick)) {
                    continue;
                }
                RitualCost instalment = PRICE.owedBy(tick, timing.workTicks()).minus(paid);
                paid = paid.plus(instalment);
            }
            assertEquals(PRICE, paid, timing.name());
        }
    }

    @Test
    @DisplayName("never owes more at an earlier tick than at a later one")
    void owedIsMonotonic() {
        RitualCost before = RitualCost.FREE;
        for (long tick = 0; tick <= 100; tick++) {
            RitualCost now = PRICE.owedBy(tick, 100);
            // minus throws on a negative field, so a decrease anywhere fails here rather than passing quietly.
            now.minus(before);
            before = now;
        }
    }

    @Test
    @DisplayName("leaves the unpaid remainder in the pockets when stopped halfway")
    void interruptionKeepsTheRemainder() {
        RitualCost paid = PRICE.owedBy(40, 80);
        RitualCost remainder = PRICE.minus(paid);
        assertEquals(PRICE, paid.plus(remainder));
        assertTrue(remainder.essence() > 0 && remainder.experience() > 0);
        // Half of 137 rounds down: a half-finished ritual has paid for no more than half of itself.
        assertEquals(68, paid.essence());
    }

    @Test
    @DisplayName("holds a single tome back until the very end")
    void aLoneReagentIsPaidLast() {
        RitualCost tome = new RitualCost(0, 0, 0, 0, 0, 1);
        assertEquals(0, tome.owedBy(79, 80).tomes());
        assertEquals(1, tome.owedBy(80, 80).tomes());
    }

    @Test
    @DisplayName("survives a price and a duration whose product overflows an int")
    void noOverflow() {
        RitualCost huge = RitualCost.of(Integer.MAX_VALUE, 0);
        assertEquals(Integer.MAX_VALUE / 2, huge.owedBy(50, 100).essence());
    }

    @Test
    @DisplayName("refuses a negative price and a refund")
    void refusesNegatives() {
        assertThrows(IllegalArgumentException.class, () -> RitualCost.of(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> RitualCost.FREE.minus(RitualCost.of(1, 0)));
    }

    @Test
    @DisplayName("checkpoints every interval, on the first tick and on the last")
    void checkpoints() {
        RitualTiming timing = RitualTiming.STANDARD;
        assertTrue(timing.isCheckpoint(0));
        assertTrue(timing.isCheckpoint(RitualKind.CHECK_INTERVAL));
        assertTrue(timing.isCheckpoint(timing.workTicks()));
        assertTrue(!timing.isCheckpoint(1));
        assertTrue(!timing.isCheckpoint(-RitualKind.CHECK_INTERVAL));
        assertEquals(0.5F, timing.progress(timing.workTicks() / 2.0));
        assertEquals(1.0F, timing.progress(timing.workTicks() * 3.0));
    }

    @Test
    @DisplayName("keeps Standard much shorter and core longer than both Aetherial and over-level work")
    void gamblesAreWatched() {
        assertTrue(RitualTiming.AETHERIAL.totalTicks() > RitualTiming.STANDARD.totalTicks() * 2);
        assertTrue(RitualTiming.OVER_LEVEL.totalTicks() > RitualTiming.AETHERIAL.totalTicks());
        assertTrue(RitualTiming.CORE.totalTicks() > RitualTiming.OVER_LEVEL.totalTicks());
    }
}
