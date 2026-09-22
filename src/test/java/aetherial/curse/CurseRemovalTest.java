package aetherial.curse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
    @DisplayName("lands the shipped default on the tenth of a per cent the user asked for")
    void theDefaultIsATenthOfAPerCent() {
        // The one figure in this file pinned to a number rather than to a rule, and it is pinned because the
        // number is the decision: the user cut the lock from 2% to 0.1% so it would be a story rather than a
        // tax. BASE_LOCK is the conditional chance and this is the product a player is actually shown, so a
        // retune of the failure curve that quietly moved the visible figure would fail here.
        //
        // One Obelisk, because that is the least a room can have and still purge at all -- the worst case, and
        // so the largest this ever is.
        assertEquals(0.1, CurseRemoval.lockChance(1) * 100.0, 0.02);
        assertEquals("0.1", CurseRemoval.warningPercent(CurseRemoval.lockChance(1)));
    }

    @Test
    @DisplayName("takes a base the world configured instead of the shipped one")
    void theBaseCanBeConfigured() {
        // The seam AeConfig.curseLockChance() feeds. Kept as a parameter so this class stays game-free and
        // NeoForge-free, which is the same arrangement BacklashChance has with Grounding's flag.
        assertTrue(CurseRemoval.lockChance(1, 0.05) > CurseRemoval.lockChance(1, CurseRemoval.BASE_LOCK));
        assertEquals(0.0, CurseRemoval.lockChance(1, 0.0));
    }

    @Test
    @DisplayName("does not raise a configured chance back up to its own floor")
    void theFloorDoesNotOverruleTheServerOwner() {
        // MIN_LOCK exists to stop the Obelisk relief reaching zero, not to overrule a server owner who asked
        // for something rarer than it. A floor that clamped the configured value upwards would mean a world
        // setting 0.0001 silently got ten times that, which is a config key that lies.
        double asked = CurseRemoval.MIN_LOCK / 10.0;
        assertTrue(CurseRemoval.lockChanceGivenFailure(0, asked) <= asked);
        assertTrue(CurseRemoval.lockChanceGivenFailure(9, asked) <= asked);
    }

    @Test
    @DisplayName("never rounds a real warning away to zero, at any room size")
    void theWarningNeverDisappears() {
        // Section 6 requires the lock to be stated plainly before the player commits, with the current odds.
        // The figure is a tenth of a per cent now, and a well-warded room drives it to thousandths -- so
        // whole-number rounding would print 0%, which is not a small warning but the absence of one.
        for (int obelisks = 0; obelisks <= 50; obelisks++) {
            String shown = CurseRemoval.warningPercent(CurseRemoval.lockChance(obelisks));
            assertNotEquals("0", shown, "the lock warning vanished at " + obelisks + " obelisks");
            assertFalse(shown.startsWith("0.0"), "the warning read as zero at " + obelisks + " obelisks");
        }
    }

    @Test
    @DisplayName("picks a format that does not lie at any of the three sizes")
    void theWarningBandsEachTellTheTruth() {
        // Whole numbers at a per cent and up, because that is what a player wants to read.
        assertEquals("2", CurseRemoval.warningPercent(0.0235));
        assertEquals("1", CurseRemoval.warningPercent(0.01));

        // One decimal below that, because 0.1% is the shipped figure and has to be printable exactly. Rounding
        // it to a whole number would print 0%, which is the bug this banding exists for.
        assertEquals("0.1", CurseRemoval.warningPercent(0.001));
        assertEquals("0.5", CurseRemoval.warningPercent(0.005));

        // And "less than" below that. Printing 0.1 for a chance twenty-five times smaller would overstate it,
        // and printing 0.0 would deny it -- this is the only one of the three that is true at that size.
        assertEquals("<0.1", CurseRemoval.warningPercent(0.00004));
    }

    @Test
    @DisplayName("shows nothing when there is genuinely nothing to warn about")
    void theWarningIsAbsentWhenTheChanceIs() {
        // The other half of the rule above. A world whose config set the chance to zero is not shown "<0.1"
        // for something that cannot happen -- that would be the same trap pointed the other way. The altar
        // drops the clause entirely when permanent_curse_lock is off, which is the other route to this.
        assertEquals("0", CurseRemoval.warningPercent(0.0));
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
