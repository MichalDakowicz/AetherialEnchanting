package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** When the seal's Mending reaches a shelf, and what the player is told when it cannot. */
class MendingFilingTest {
    @Test
    @DisplayName("the seal files with a shelf's room and a blank book, and asks for no stone")
    void atSeal() {
        assertEquals(MendingFiling.FILES, MendingFiling.atSeal(1, 1));
        assertEquals(MendingFiling.NEEDS_BLANK_BOOK, MendingFiling.atSeal(0, 5));
        assertEquals(MendingFiling.LIBRARY_FULL, MendingFiling.atSeal(3, 0));
    }

    @Test
    @DisplayName("the free removal also needs an Unbinding Stone")
    void removalNeedsAStone() {
        assertEquals(MendingFiling.FILES, MendingFiling.removal(true, 1, 1, 1));
        assertEquals(MendingFiling.NEEDS_UNBINDING_STONE, MendingFiling.removal(true, 0, 1, 1));
        assertEquals(MendingFiling.NEEDS_BLANK_BOOK, MendingFiling.removal(true, 1, 0, 1));
        assertEquals(MendingFiling.LIBRARY_FULL, MendingFiling.removal(true, 1, 1, 0));
    }

    @Test
    @DisplayName("says what is true of the item before what is true of the room")
    void precedence() {
        assertEquals(MendingFiling.NOT_OWED, MendingFiling.removal(false, 0, 0, 0));
        assertEquals(MendingFiling.NEEDS_UNBINDING_STONE, MendingFiling.removal(true, 0, 0, 0));
        assertEquals(MendingFiling.LIBRARY_FULL, MendingFiling.removal(true, 1, 0, 0));
    }
}
