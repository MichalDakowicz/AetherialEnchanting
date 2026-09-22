package aetherial.extract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Extraction's price, tested for its rules rather than its numbers.
 *
 * <p>Every constant in {@link ExtractionCost} is provisional, so almost nothing here asserts a figure. What is
 * asserted is what the rest of the mod — and section 5's own argument — is entitled to rely on when they are
 * retuned: that pulling a higher level costs more, that pulling anything costs something, and that a batch
 * costs exactly what its parts cost.
 */
class ExtractionCostTest {
    @Test
    @DisplayName("charges for a level-one enchantment at all")
    void isNeverFree() {
        // The floor term. Without it, extracting the cheapest thing on an item is a free tidy-up rather than a
        // transaction, and section 5's liquidity worry starts at the bottom of the ladder rather than the top.
        assertTrue(ExtractionCost.essenceFor(1) > 0);
        assertTrue(ExtractionCost.experienceFor(1) > 0);
    }

    @Test
    @DisplayName("makes a higher level cost more, in both currencies")
    void scalesWithLevel() {
        // Section 5's named risk: enchantments become fully liquid and the vanilla table stops mattering. A
        // flat price would make stripping a maxed item the cheapest route to a top-tier book.
        for (int level = 1; level < 12; level++) {
            assertTrue(ExtractionCost.essenceFor(level + 1) > ExtractionCost.essenceFor(level));
            assertTrue(ExtractionCost.experienceFor(level + 1) > ExtractionCost.experienceFor(level));
        }
    }

    @Test
    @DisplayName("prices a batch as the sum of its parts, with no discount")
    void doesNotDiscountBatches() {
        // Deliberate. The stones already pay for themselves in tempo, and a price break would mean the same
        // four enchantments cost different amounts depending on how the player happened to click.
        assertEquals(ExtractionCost.essenceFor(3) + ExtractionCost.essenceFor(5),
                ExtractionCost.essenceForAll(3, 5));
        assertEquals(ExtractionCost.experienceFor(3) + ExtractionCost.experienceFor(5),
                ExtractionCost.experienceForAll(3, 5));
    }

    @Test
    @DisplayName("charges nothing for nothing")
    void chargesNothingForAnEmptySelection() {
        // The verdict refuses an empty selection before the price is ever asked for, but a cost function that
        // answered with the floor term for a selection of none would make that refusal the only thing standing
        // between a player and being charged for a click that did nothing.
        assertEquals(0, ExtractionCost.essenceForAll());
        assertEquals(0, ExtractionCost.experienceForAll());
    }

    @Test
    @DisplayName("treats a level below one as level one rather than as a discount")
    void clampsNonsenseLevels() {
        // LibraryEntry rejects a level below one outright, so this cannot arrive from the mod's own path. It
        // can arrive from a command-given item, and a negative level subtracting from the floor would make a
        // malformed stack the cheapest thing in the game to strip.
        assertEquals(ExtractionCost.essenceFor(1), ExtractionCost.essenceFor(0));
        assertEquals(ExtractionCost.experienceFor(1), ExtractionCost.experienceFor(-4));
    }

    @Test
    @DisplayName("makes the over-cap ritual cost several times an ordinary pull")
    void theRitualIsExpensive() {
        // Section 5 calls it "an expensive ritual" in as many words, and the number has a job: free movement of
        // over-cap levels would make over-cap books the server economy and bypass the altar's cost curve, which
        // is the thing gating the whole mod, by trade.
        //
        // Asserted as a multiple rather than as a figure, so a tuning pass on the ordinary price cannot make the
        // ritual cheap without this failing.
        assertTrue(ExtractionCost.ritualEssenceFor(6, 1) > 2 * ExtractionCost.essenceFor(6));
        assertTrue(ExtractionCost.ritualExperienceFor(6, 1) > 2 * ExtractionCost.experienceFor(6));
    }

    @Test
    @DisplayName("makes a deeper level cost more to pull than a shallower one at the same level")
    void theRitualScalesWithDepth() {
        // Depth is where liquidity does the most damage: a deep level is the mod's whole progression curve
        // wearing a book's shape. The price climbing faster than the level does is what keeps the cheapest
        // route to a Sharpness VIII being to build the room that makes one.
        assertTrue(ExtractionCost.ritualEssenceFor(8, 3) > ExtractionCost.ritualEssenceFor(8, 1));
        assertTrue(ExtractionCost.ritualExperienceFor(8, 3) > ExtractionCost.ritualExperienceFor(8, 1));
    }

    @Test
    @DisplayName("keeps the ritual price tied to the ordinary one")
    void theRitualIsAMultipleRatherThanASecondCurve() {
        // The decision the two RITUAL_ constants encode: a multiplier rather than an independent formula, so
        // every future edit to the ordinary slope reaches both operations. A level that got dearer to pull must
        // not be able to quietly get cheaper to gamble on.
        assertEquals(0, ExtractionCost.ritualEssenceFor(5, 2) % ExtractionCost.essenceFor(5));
        assertEquals(0, ExtractionCost.ritualExperienceFor(5, 2) % ExtractionCost.experienceFor(5));
    }

    @Test
    @DisplayName("treats a depth below one as depth one rather than as a free ritual")
    void clampsNonsenseDepths() {
        // OverCapVerdict refuses a depth of zero before the price is asked for, so this cannot arrive from the
        // mod's own path. It can arrive from a screen drawing a figure for a row it should not have drawn, and
        // a wrong number there is a far better outcome than a crash.
        assertEquals(ExtractionCost.ritualEssenceFor(5, 1), ExtractionCost.ritualEssenceFor(5, 0));
        assertEquals(ExtractionCost.ritualExperienceFor(5, 1), ExtractionCost.ritualExperienceFor(5, -2));
    }
}
