package aetherial.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The library's arithmetic, tested without a game.
 *
 * <p>The cases worth having are the ones whose failure a player would experience as a lost book: an add that
 * reports success at the capacity boundary, a remove that reports success for something absent, and a library
 * that throws away its overflow when shelves come down. None of those produce an exception in play — they
 * produce an item that went in and never came out.
 *
 * <p>No number here is a capacity figure. Books per shelf is still-open 13; these are the rules that number
 * will have to obey whatever it turns out to be.
 */
class LibraryTest {
    private static final LibraryEntry SHARPNESS_V = new LibraryEntry("minecraft:sharpness", 5);
    private static final LibraryEntry SHARPNESS_IV = new LibraryEntry("minecraft:sharpness", 4);
    private static final LibraryEntry SIPHON_II = new LibraryEntry("aetherial:siphon", 2);

    /** Files entries into a fresh library with room to spare, so a case can start from a stocked one. */
    private static Library stocked(LibraryEntry... entries) {
        Library library = Library.EMPTY;
        for (LibraryEntry entry : entries) {
            library = library.add(entry, Integer.MAX_VALUE).orElseThrow();
        }
        return library;
    }

    @Nested
    @DisplayName("an entry")
    class Entries {
        @Test
        @DisplayName("refuses a blank id or a level below one")
        void refusesNonsense() {
            // Constructed by this mod at the moment of storing, never read off a save -- so a bad one is a
            // caller bug, and accepting it would file a book that cannot exist.
            assertThrows(IllegalArgumentException.class, () -> new LibraryEntry("", 3));
            assertThrows(IllegalArgumentException.class, () -> new LibraryEntry("minecraft:sharpness", 0));
        }

        @Test
        @DisplayName("level is part of the identity, not a quantity")
        void levelIsIdentity() {
            assertFalse(SHARPNESS_IV.equals(SHARPNESS_V));
            Library library = stocked(SHARPNESS_IV, SHARPNESS_V);
            assertEquals(2, library.distinct());
            assertEquals(1, library.count(SHARPNESS_IV));
        }

        @Test
        @DisplayName("matches on the whole id and on the path alone")
        void matchesIdAndPath() {
            assertTrue(SHARPNESS_V.matches("sharp"));
            assertTrue(SHARPNESS_V.matches("minecraft:"));
            assertTrue(SHARPNESS_V.matches("SHARPNESS"));
            assertFalse(SHARPNESS_V.matches("looting"));
        }

        @Test
        @DisplayName("a blank query matches everything, so an empty search box needs no special case")
        void blankQueryMatchesAll() {
            assertTrue(SHARPNESS_V.matches(""));
            assertTrue(SHARPNESS_V.matches("   "));
        }
    }

    @Nested
    @DisplayName("filing")
    class Filing {
        @Test
        @DisplayName("counts identical entries rather than listing them twice")
        void countsRatherThanLists() {
            Library library = stocked(SHARPNESS_V, SHARPNESS_V, SHARPNESS_V);
            assertEquals(3, library.size());
            assertEquals(1, library.distinct());
            assertEquals(3, library.count(SHARPNESS_V));
        }

        @Test
        @DisplayName("fills exactly to capacity and refuses the next one")
        void refusesAtCapacity() {
            // The boundary a player meets. An add that succeeded here would consume the item and store nothing.
            Library library = Library.EMPTY.add(SHARPNESS_V, 2).orElseThrow()
                .add(SHARPNESS_IV, 2).orElseThrow();

            assertEquals(2, library.size());
            assertEquals(Optional.empty(), library.add(SIPHON_II, 2));
        }

        @Test
        @DisplayName("a room with no shelves stores nothing at all")
        void zeroCapacityStoresNothing() {
            // Section 14's shelf is what unlocks the library; a capacity of zero has to mean exactly that.
            assertEquals(Optional.empty(), Library.EMPTY.add(SHARPNESS_V, 0));
        }

        @Test
        @DisplayName("a refused add leaves the original untouched")
        void refusedAddChangesNothing() {
            Library library = stocked(SHARPNESS_V);
            assertEquals(Optional.empty(), library.add(SIPHON_II, 1));
            assertEquals(1, library.size());
            assertFalse(library.contains(SIPHON_II));
        }
    }

    @Nested
    @DisplayName("taking out")
    class TakingOut {
        @Test
        @DisplayName("refuses something the library never held")
        void refusesAbsent() {
            // A caller that minted a book on a success here would mint one out of nothing.
            assertEquals(Optional.empty(), stocked(SHARPNESS_V).remove(SIPHON_II));
        }

        @Test
        @DisplayName("takes one at a time, and the last one removes the row")
        void lastRemovalDropsTheRow() {
            Library library = stocked(SHARPNESS_V, SHARPNESS_V);

            library = library.remove(SHARPNESS_V).orElseThrow();
            assertEquals(1, library.count(SHARPNESS_V));
            assertEquals(1, library.distinct());

            library = library.remove(SHARPNESS_V).orElseThrow();
            assertEquals(0, library.count(SHARPNESS_V));
            // A zero left behind would show a player an empty row they cannot take anything out of.
            assertEquals(0, library.distinct());
            assertTrue(library.isEmpty());
        }
    }

    @Nested
    @DisplayName("when shelves come down")
    class OverCapacity {
        @Test
        @DisplayName("keeps everything it holds and only refuses to take more")
        void keepsOverflow() {
            // The rule that matters: enchantment substance is conserved unless someone decides otherwise and
            // pays for it. Dropping the overflow would be the mod destroying something nobody chose to destroy.
            Library library = stocked(SHARPNESS_V, SHARPNESS_IV, SIPHON_II);

            assertTrue(library.isOverCapacity(2));
            assertEquals(3, library.size());
            assertEquals(Optional.empty(), library.add(SHARPNESS_V, 2));
            assertTrue(library.contains(SIPHON_II));
        }

        @Test
        @DisplayName("is not over capacity when it exactly fits")
        void exactFitIsNotOver() {
            assertFalse(stocked(SHARPNESS_V, SHARPNESS_IV).isOverCapacity(2));
        }
    }

    @Nested
    @DisplayName("reading")
    class Reading {
        @Test
        @DisplayName("orders by id, then by level with the highest first")
        void ordersHighestLevelFirst() {
            // Ascending would bury the level a player built the room for under the ones they outgrew.
            Library library = stocked(SHARPNESS_IV, SIPHON_II, SHARPNESS_V);
            assertEquals(List.of(SIPHON_II, SHARPNESS_V, SHARPNESS_IV), library.entries());
        }

        @Test
        @DisplayName("search keeps that order and narrows the rows")
        void searchNarrowsInOrder() {
            Library library = stocked(SHARPNESS_IV, SIPHON_II, SHARPNESS_V);
            assertEquals(List.of(SHARPNESS_V, SHARPNESS_IV), library.matching("sharpness"));
            assertEquals(List.of(SIPHON_II), library.matching("aetherial"));
            assertEquals(List.of(), library.matching("fortune"));
        }
    }
}
