package aetherial.curse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Section 6's odds, tested for their rules rather than their numbers.
 *
 * <p>Every constant in {@link CurseRemoval} is provisional except the two floors, so almost nothing here
 * asserts a figure. What is asserted is what section 6 is entitled to rely on when the rest are retuned: that
 * building Warding Obelisks helps twice over, that a purge never becomes certain, and — the one that matters
 * most — that the warning a player is shown can never round away to nothing.
 */
class CurseRemovalTest {
    @Test
    @DisplayName("lets Warding Obelisks buy better purge odds")
    void obelisksHelpTheOdds() {
        // Section 14 gives that role "purge odds, and cuts the permanent-lock chance". This is the first half.
        assertTrue(CurseRemoval.failureChance(2) < CurseRemoval.failureChance(1));
        assertTrue(CurseRemoval.failureChance(4) < CurseRemoval.failureChance(2));
    }

    @Test
    @DisplayName("lets Warding Obelisks cut the lock chance as well")
    void obelisksHelpTheLock() {
        // The second half, and the reason the lock is built as conditional on the failure: one component
        // reduces both rolls, so building the room helps twice over on the harshest outcome in the mod.
        assertTrue(CurseRemoval.lockChanceGivenFailure(2) < CurseRemoval.lockChanceGivenFailure(1));
        assertTrue(CurseRemoval.lockChance(4) < CurseRemoval.lockChance(1));
    }

    @Test
    @DisplayName("never makes a purge certain, however big the room")
    void keepsTheGamble() {
        // MIN_FAILURE is a rule and not a tuning number, the same standing RitualRisk.MIN_FAILURE has. A purge
        // a big enough room made certain would turn the harshest thing in the mod into a chore with a known
        // price, which is exactly what section 6 says a curse must not become.
        //
        // Asserted at an absurd number of Obelisks rather than a plausible one, because what this guards
        // against is a relief term going negative rather than one that is merely generous.
        for (int obelisks = 0; obelisks <= 200; obelisks++) {
            assertTrue(CurseRemoval.failureChance(obelisks) >= CurseRemoval.MIN_FAILURE,
                "a purge became certain at " + obelisks + " obelisks");
        }
    }

    @Test
    @DisplayName("keeps the all-in lock chance well under the failure chance")
    void theLockIsRarerThanTheFailure() {
        // What "very small" means once the lock is conditional: the unconditional odds are the product of two
        // fractions, so the figure stays small however either half is retuned. This is the property the
        // conditional design was chosen for, so it is asserted rather than assumed.
        for (int obelisks = 1; obelisks <= 10; obelisks++) {
            assertTrue(CurseRemoval.lockChance(obelisks) < CurseRemoval.failureChance(obelisks));
            assertTrue(CurseRemoval.lockChance(obelisks) < 0.1,
                "the all-in lock chance at " + obelisks + " obelisks is not small");
        }
    }

    @Test
    @DisplayName("never rounds a real warning away to zero")
    void theWarningNeverDisappears() {
        // Section 6 requires the lock to be stated plainly before the player commits, with the current odds.
        // In a well-built room the all-in chance is a fraction of a per cent, and ordinary rounding would print
        // that as 0% -- which is not a small warning, it is the absence of one. Anything that can happen has to
        // read as at least one.
        assertEquals(1, CurseRemoval.warningPercent(0.001));
        assertEquals(1, CurseRemoval.warningPercent(0.004));
        for (int obelisks = 0; obelisks <= 50; obelisks++) {
            assertTrue(CurseRemoval.warningPercent(CurseRemoval.lockChance(obelisks)) >= 1,
                "the lock warning vanished at " + obelisks + " obelisks");
        }
    }

    @Test
    @DisplayName("shows nothing when there is genuinely nothing to warn about")
    void theWarningIsAbsentWhenTheChanceIs() {
        // The other half of the rule above. A server that turned the lock off in config is not being shown "1%"
        // for something that cannot happen -- that would be the same trap pointed the other way.
        assertEquals(0, CurseRemoval.warningPercent(0.0));
    }

    @Test
    @DisplayName("charges the same for every curse")
    void thePriceIsFlat() {
        // The one place this ritual's arithmetic departs from section 5's. Every vanilla curse is a single
        // level, so a slope would be a term always multiplied by one -- a knob that looks like it does
        // something and does not.
        assertTrue(CurseRemoval.ESSENCE > 0);
        assertTrue(CurseRemoval.EXPERIENCE > 0);
    }
}
