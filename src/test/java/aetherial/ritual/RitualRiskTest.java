package aetherial.ritual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The failure curve, tested for its rules rather than its numbers.
 *
 * <p>Every constant in {@link RitualRisk} is provisional except {@link RitualRisk#MIN_FAILURE}, so almost
 * nothing here asserts a figure. What is asserted is what section 5 is entitled to rely on when the rest are
 * retuned: that a deeper pull is riskier, that decoration helps and cannot make the gamble disappear, and that
 * the odds a surface states are the odds the roll is taken against.
 */
class RitualRiskTest {
    @Test
    @DisplayName("makes a deeper level riskier")
    void scalesWithDepth() {
        // Section 5's whole framing: over-cap levels are borrowed, and the mod is about the price of the loan.
        // A curve flat in depth would make the eighth level of Sharpness exactly as safe to move as the sixth.
        assertTrue(RitualRisk.failureChance(2, 0) > RitualRisk.failureChance(1, 0));
        assertTrue(RitualRisk.failureChance(3, 0) > RitualRisk.failureChance(2, 0));
    }

    @Test
    @DisplayName("is dangerous at the first level past the cap")
    void hasAFloorInDepth() {
        // The floor term, which is what stops depth one being an ordinary extraction wearing a longer name.
        assertTrue(RitualRisk.failureChance(1, 0) > 0.0);
    }

    @Test
    @DisplayName("lets ambience buy better odds")
    void ambienceHelps() {
        // Section 14 gives the free tier three jobs -- rituals are faster, cheaper and better -- and this is
        // "better". Before this, nothing in the mod consumed the PROCESS contribution at all.
        assertTrue(RitualRisk.failureChance(2, 2) < RitualRisk.failureChance(2, 0));
        assertTrue(RitualRisk.failureChance(2, 4) < RitualRisk.failureChance(2, 2));
    }

    @Test
    @DisplayName("never lets ambience make a ritual safe")
    void keepsTheGamble() {
        // MIN_FAILURE is the one constant here that is a rule rather than a tuning number. Section 5's argument
        // is that this is a gamble the player can afford to lose, so they will actually take it -- and a gamble
        // with no losing side is a purchase. A room decorated far enough to drive the chance to zero would
        // delete the section rather than tune it.
        //
        // Asserted at an absurd amount of ambience rather than at a plausible one, because the failure this
        // guards against is a relief term that goes negative rather than one that is merely generous.
        for (int steps = 0; steps <= 200; steps++) {
            assertTrue(RitualRisk.failureChance(1, steps) >= RitualRisk.MIN_FAILURE,
                "a ritual became safe at " + steps + " steps of ambience");
        }
    }

    @Test
    @DisplayName("never promises certain failure")
    void staysUnderCertainty() {
        // The mirror of the rule above, and a tuning number rather than a rule: a ritual whose odds a player
        // reads as "probably not" is one nobody ever performs.
        for (int depth = 1; depth <= 50; depth++) {
            assertTrue(RitualRisk.failureChance(depth, 0) <= RitualRisk.MAX_FAILURE);
            assertTrue(RitualRisk.failureChance(depth, 0) < 1.0);
        }
    }

    @Test
    @DisplayName("loses to a roll of one, whatever the chance")
    void aRollOfOneNeverFails() {
        // What AeRitualDice.NEVER_FAILS relies on, and it relies on the comparison rather than on MAX_FAILURE
        // staying below one. A "never" that quietly started failing would put an intermittent gametest back in
        // a form nobody would look for twice, which is the bug AeBacklashDice was written to document.
        assertFalse(RitualRisk.fails(1.0, 1.0));
        assertFalse(RitualRisk.fails(RitualRisk.MAX_FAILURE, 1.0));
    }

    @Test
    @DisplayName("fails on a roll of zero whenever anything can fail")
    void aRollOfZeroAlwaysFails() {
        // The other half of the seam. AeRitualDice.ALWAYS_FAILS forces the coin and never the rules, so it has
        // to lose against the smallest chance this class can produce.
        assertTrue(RitualRisk.fails(RitualRisk.MIN_FAILURE, 0.0));
    }

    @Test
    @DisplayName("states the chance of succeeding, rounded")
    void percentIsTheComplementRounded() {
        // Success rather than failure, because every other figure on the altar's panel is something the player
        // gets for their money. Rounded rather than truncated: a 94.6% chance shown as 94 is a lie a player can
        // catch by doing the arithmetic themselves.
        assertEquals(100, RitualRisk.successPercent(0.0));
        assertEquals(75, RitualRisk.successPercent(0.25));
        assertEquals(95, RitualRisk.successPercent(0.054));
    }
}
