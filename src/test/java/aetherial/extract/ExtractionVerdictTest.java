package aetherial.extract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Extraction's refusals, and above all the order they come in.
 *
 * <p>Getting the order wrong breaks nothing and misleads everybody, which is exactly why it is tested rather
 * than left to read correctly. Each case below asserts one precedence pair that could plausibly have gone the
 * other way.
 */
class ExtractionVerdictTest {
    /**
     * One call shaped so a case can break one thing and only that thing.
     *
     * <p>{@code carried} and {@code takeable} are separate because the class turns on their difference: an item
     * with three enchantments of which none is takeable is a quite different sentence from an item with none.
     */
    private static ExtractionVerdict decide(boolean hasItem, int carried, int takeable, int chosen,
                                            boolean chosenCursed, boolean chosenOverCap,
                                            boolean carriedCursed, boolean carriedOverCap,
                                            int allowance, int blankBooks,
                                            int essence, int essenceCost,
                                            int experience, int experienceCost) {
        return ExtractionVerdict.decide(hasItem,
                new ExtractionVerdict.Choice(carried, takeable, chosen,
                        chosenCursed, chosenOverCap, carriedCursed, carriedOverCap),
                allowance, blankBooks,
                new ExtractionVerdict.Price(essence, essenceCost, experience, experienceCost));
    }

    /** The ordinary case: three takeable enchantments, one ticked, a room and a wallet that refuse nothing. */
    private static ExtractionVerdict ready() {
        return decide(true, 3, 3, 1, false, false, false, false, 2, 10, 100, 10, 1000, 100);
    }

    @Test
    @DisplayName("allows the ordinary case")
    void allowsTheOrdinaryCase() {
        assertEquals(ExtractionVerdict.ALLOWED, ready());
        assertTrue(ready().allowed());
        assertFalse(ExtractionVerdict.NEEDS_BLANK_BOOKS.allowed());
    }

    @Nested
    @DisplayName("what is true of the item comes first")
    class ItemFirst {
        @Test
        @DisplayName("an empty slot outranks everything, including an empty wallet")
        void emptySlotFirst() {
            // Every other check after this one is a question about an item that is not there.
            assertEquals(ExtractionVerdict.NOTHING_IN_SLOT,
                    decide(false, 0, 0, 0, false, false, false, false, 0, 0, 0, 99, 0, 99));
        }

        @Test
        @DisplayName("a bare item is told it has nothing to give, not that it chose nothing")
        void bareItemIsNotAskedToChoose() {
            // A player who put a plain pickaxe in the slot is not waiting to be told to tick something.
            assertEquals(ExtractionVerdict.NOTHING_TO_TAKE,
                    decide(true, 0, 0, 0, false, false, false, false, 2, 10, 100, 0, 1000, 0));
        }

        @Test
        @DisplayName("a curse is named before an over-cap level")
        void curseBeforeOverCap() {
            // Both are "not through this door" and each has a different other door. The curse goes first
            // because it is the one a player most often ticks by accident, having selected everything on a
            // found item.
            assertEquals(ExtractionVerdict.CURSED,
                    decide(true, 3, 3, 2, true, true, true, true, 2, 10, 100, 10, 1000, 100));
        }

        @Test
        @DisplayName("an over-cap level is refused rather than quietly priced")
        void overCapNeedsItsOwnRitual() {
            // Section 5: moving one is an expensive ritual with a real failure chance, which is what stops
            // over-cap books becoming the server economy. Free movement here would delete that.
            assertEquals(ExtractionVerdict.OVER_CAP_NEEDS_RITUAL,
                    decide(true, 3, 3, 1, false, true, false, true, 2, 10, 100, 10, 1000, 100));
        }

        @Test
        @DisplayName("an item whose every enchantment is refused is told why, not told it is empty")
        void explainsAnItemWithNothingTakeable() {
            // The case a gametest found. The screen will not let a curse be ticked, so a cursed-only sword
            // arrives with nothing chosen -- and "nothing on this to take" is false in the way that matters,
            // because there is something on it and the player needs to go and find the other door.
            assertEquals(ExtractionVerdict.CURSED,
                    decide(true, 1, 0, 0, false, false, true, false, 2, 10, 100, 0, 1000, 0));
            assertEquals(ExtractionVerdict.OVER_CAP_NEEDS_RITUAL,
                    decide(true, 1, 0, 0, false, false, false, true, 2, 10, 100, 0, 1000, 0));
        }

        @Test
        @DisplayName("names the curse first when an item carries one of each and neither can be ticked")
        void curseWinsTheExplanationToo() {
            // The same precedence as the ticked case above, so the two branches cannot teach a player two
            // different orders for the same pair of problems.
            assertEquals(ExtractionVerdict.CURSED,
                    decide(true, 2, 0, 0, false, false, true, true, 2, 10, 100, 0, 1000, 0));
        }

        @Test
        @DisplayName("an item with something takeable on it is asked to choose")
        void stillAsksToChoose() {
            // The other side of that branch: a cursed sword that ALSO carries a plain Sharpness has something
            // to offer, so the honest answer is the invitation rather than the refusal.
            assertEquals(ExtractionVerdict.NOTHING_CHOSEN,
                    decide(true, 2, 1, 0, false, false, true, false, 2, 10, 100, 0, 1000, 0));
        }

        @Test
        @DisplayName("an item's own trouble outranks the room's")
        void itemBeatsRoom() {
            assertEquals(ExtractionVerdict.CURSED,
                    decide(true, 3, 3, 1, true, false, true, false, 0, 0, 0, 10, 0, 100));
        }
    }

    @Nested
    @DisplayName("then what is true of the room")
    class RoomSecond {
        @Test
        @DisplayName("no Unbinding Stone means no extraction at all")
        void needsAStone() {
            // Section 14 gives that role extraction, and its count is the batch size -- so none is none.
            assertEquals(ExtractionVerdict.NEEDS_UNBINDING_STONE,
                    decide(true, 3, 3, 1, false, false, false, false, 0, 10, 100, 10, 1000, 100));
        }

        @Test
        @DisplayName("missing blank books are named before the player is told to untick something")
        void missingBooksBeatTooMany() {
            // The case this whole ordering exists for. Unticking cannot fix a library with no room in it, and
            // offering it as the fix is the same mistake as telling someone to build a Brazier that would not
            // have helped.
            assertEquals(ExtractionVerdict.NEEDS_BLANK_BOOKS,
                    decide(true, 3, 3, 3, false, false, false, false, 1, 0, 100, 10, 1000, 100));
        }

        @Test
        @DisplayName("too many chosen is only ever said when unticking would work")
        void tooManyIsAlwaysActionable() {
            assertEquals(ExtractionVerdict.TOO_MANY_CHOSEN,
                    decide(true, 3, 3, 3, false, false, false, false, 1, 10, 100, 10, 1000, 100));
            assertEquals(ExtractionVerdict.TOO_MANY_CHOSEN,
                    decide(true, 3, 3, 3, false, false, false, false, 5, 2, 100, 10, 1000, 100));
        }

        @Test
        @DisplayName("takes the tighter of the two limits, whichever it is")
        void takesTheTighterLimit() {
            // The room can pull five and the shelves can hold two: two is the answer, and the reverse case has
            // to work the same way or the batch silently depends on which limit the author thought of first.
            assertEquals(ExtractionVerdict.ALLOWED,
                    decide(true, 3, 3, 2, false, false, false, false, 5, 2, 100, 10, 1000, 100));
            assertEquals(ExtractionVerdict.ALLOWED,
                    decide(true, 3, 3, 2, false, false, false, false, 2, 5, 100, 10, 1000, 100));
        }

        @Test
        @DisplayName("the room's trouble outranks the player's pockets")
        void roomBeatsPockets() {
            assertEquals(ExtractionVerdict.NEEDS_UNBINDING_STONE,
                    decide(true, 3, 3, 1, false, false, false, false, 0, 10, 0, 10, 0, 100));
        }
    }

    @Nested
    @DisplayName("and the pockets last")
    class PocketsLast {
        @Test
        @DisplayName("essence before experience")
        void essenceFirst() {
            // Arbitrary between the two in the way the pairs above are not, but fixed and tested rather than
            // incidental: a surface that named a different shortfall on two identical clicks reads as a bug.
            assertEquals(ExtractionVerdict.NOT_ENOUGH_ESSENCE,
                    decide(true, 3, 3, 1, false, false, false, false, 2, 10, 0, 10, 0, 100));
        }

        @Test
        @DisplayName("experience is measured in points, so exact change is enough")
        void exactChangeIsEnough() {
            assertEquals(ExtractionVerdict.ALLOWED,
                    decide(true, 3, 3, 1, false, false, false, false, 2, 10, 10, 10, 100, 100));
            assertEquals(ExtractionVerdict.NOT_ENOUGH_EXPERIENCE,
                    decide(true, 3, 3, 1, false, false, false, false, 2, 10, 10, 10, 99, 100));
        }
    }
}
