package aetherial.curse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Section 6's verdict, tested for its <b>precedence</b> rather than for its list.
 *
 * <p>Several refusals are true at once for almost every failing item and the surface shows one sentence, so the
 * order is the whole of the class. Two of the orderings here are decisions rather than consequences, and both
 * have a case of their own.
 */
class CurseVerdictTest {
    private static final int RICH = 1_000_000;

    private static CurseVerdict decide(CurseVerdict.Choice choice, CurseFate fate, int obelisks, int libraryFree) {
        return CurseVerdict.decide(true, choice, fate, obelisks, libraryFree,
            16,
            new CurseVerdict.Price(RICH, 60, RICH, 320));
    }

    /** One unlocked curse ticked: the ordinary shape of an allowed purge. */
    private static CurseVerdict.Choice one() {
        return new CurseVerdict.Choice(1, 1, 1, false);
    }

    @Test
    @DisplayName("allows one curse in a room with an obelisk")
    void allowsTheOrdinaryCase() {
        assertEquals(CurseVerdict.ALLOWED, decide(one(), CurseFate.TO_LIBRARY, 1, 16));
    }

    @Test
    @DisplayName("asks for an item before anything else")
    void itemFirst() {
        assertEquals(CurseVerdict.NOTHING_IN_SLOT, CurseVerdict.decide(false, one(), CurseFate.TO_LIBRARY, 0, 0, 0,
            new CurseVerdict.Price(0, 60, 0, 320)));
    }

    @Test
    @DisplayName("tells an uncursed item this ritual is not for it")
    void noCurseBeatsNothingChosen() {
        assertEquals(CurseVerdict.NO_CURSE,
            decide(new CurseVerdict.Choice(0, 0, 0, false), CurseFate.TO_LIBRARY, 4, 16));
    }

    @Test
    @DisplayName("refuses a mixed selection")
    void refusesAMixedSelection() {
        // The selection the screen cannot build and a packet can. Every operation on this panel refuses one.
        assertEquals(CurseVerdict.NOT_A_CURSE,
            decide(new CurseVerdict.Choice(1, 2, 1, false), CurseFate.TO_LIBRARY, 4, 16));
    }

    @Test
    @DisplayName("says a curse is locked before it offers anything a player could build or buy")
    void lockedBeatsEveryRoomAndPocketGate() {
        // The decision this class turns on. LOCKED is the only refusal here that no amount of building, essence
        // or patience will ever change, so naming a fix first would be the altar promising something it knows
        // is impossible -- and it is the cruellest sentence the mod can produce, so it has to be the first one
        // said rather than the last.
        CurseVerdict.Choice locked = new CurseVerdict.Choice(1, 1, 1, true);
        assertEquals(CurseVerdict.LOCKED, CurseVerdict.decide(true, locked, CurseFate.TO_LIBRARY, 0, 0, 0,
            new CurseVerdict.Price(0, 60, 0, 320)));
    }

    @Test
    @DisplayName("offers the unticking before it offers a building project")
    void oneAtATimeBeatsTheRoomGates() {
        assertEquals(CurseVerdict.ONE_AT_A_TIME,
            decide(new CurseVerdict.Choice(2, 2, 2, false), CurseFate.TO_LIBRARY, 0, 0));
    }

    @Test
    @DisplayName("refuses a room with no Warding Obelisk")
    void needsAnObelisk() {
        // Section 14 gives that role curse purging, and its count scales the odds twice over. A room with none
        // can do nothing here at all.
        assertEquals(CurseVerdict.NEEDS_WARDING_OBELISK, decide(one(), CurseFate.TO_LIBRARY, 0, 16));
    }

    @Test
    @DisplayName("only makes a full library a refusal when the curse is going to the shelves")
    void libraryOnlyMattersWhenFiling() {
        // The second decision this class turns on, and the user's three-way answer is what gives it teeth: of
        // the three fates only one needs shelf space, so a full library refuses exactly one of them. Telling a
        // player to clear a shelf they were never going to use is the same mistake as naming a Brazier that
        // would not have helped -- and with TO_BOOK it would be worse than useless, since that fate is the one
        // that still works in a room with no library at all.
        assertEquals(CurseVerdict.LIBRARY_FULL, decide(one(), CurseFate.TO_LIBRARY, 4, 0));
        assertEquals(CurseVerdict.ALLOWED, decide(one(), CurseFate.TO_BOOK, 4, 0));
        assertEquals(CurseVerdict.ALLOWED, decide(one(), CurseFate.DESTROYED, 4, 0));
    }

    @Test
    @DisplayName("the book fate needs an ordinary book but the other fates do not")
    void blankBookOnlyMattersWhenBooking() {
        CurseVerdict.Price rich = new CurseVerdict.Price(RICH, 60, RICH, 320);
        assertEquals(CurseVerdict.NEEDS_BLANK_BOOK,
            CurseVerdict.decide(true, one(), CurseFate.TO_BOOK, 4, 16, 0, rich));
        assertEquals(CurseVerdict.ALLOWED,
            CurseVerdict.decide(true, one(), CurseFate.TO_LIBRARY, 4, 16, 0, rich));
        assertEquals(CurseVerdict.ALLOWED,
            CurseVerdict.decide(true, one(), CurseFate.DESTROYED, 4, 16, 0, rich));
    }

    @Test
    @DisplayName("keeps the two conserving fates together and the destroying one apart")
    void conservationIsThePairing() {
        // The line the mod's own rule is drawn along, asserted so that adding a fourth fate has to decide which
        // side it is on rather than defaulting to one silently.
        assertTrue(CurseFate.TO_LIBRARY.conserves());
        assertTrue(CurseFate.TO_BOOK.conserves());
        assertFalse(CurseFate.DESTROYED.conserves());
    }

    @Test
    @DisplayName("says what is true of the room before what is true of the pockets")
    void roomBeforePockets() {
        assertEquals(CurseVerdict.NEEDS_WARDING_OBELISK, CurseVerdict.decide(true, one(), CurseFate.TO_LIBRARY, 0, 16, 16,
            new CurseVerdict.Price(0, 60, 0, 320)));
    }

    @Test
    @DisplayName("names the essence shortfall before the experience one")
    void essenceBeforeExperience() {
        assertEquals(CurseVerdict.NOT_ENOUGH_ESSENCE, CurseVerdict.decide(true, one(), CurseFate.TO_LIBRARY, 4, 16, 16,
            new CurseVerdict.Price(0, 60, 0, 320)));
        assertEquals(CurseVerdict.NOT_ENOUGH_EXPERIENCE, CurseVerdict.decide(true, one(), CurseFate.TO_LIBRARY, 4, 16, 16,
            new CurseVerdict.Price(RICH, 60, 0, 320)));
    }
}
