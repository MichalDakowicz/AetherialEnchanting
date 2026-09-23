package aetherial.extract;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Section 5's ritual verdict, tested for its <b>precedence</b> rather than for its list.
 *
 * <p>Several of these are true at once for almost every failing item and the surface shows one sentence, so the
 * order is the whole of the class — a verdict that names a true-but-useless reason has still wasted the
 * player's evening. Each case below therefore sets up a situation where two or more refusals hold and asserts
 * which one is spoken.
 */
class OverCapVerdictTest {
    /** A room and a purse that would say yes to anything, so each case is about the one thing it varies. */
    private static final int RICH = 1_000_000;

    private static OverCapVerdict decide(OverCapVerdict.Choice choice) {
        return decide(choice, 4, 4, 16);
    }

    private static OverCapVerdict decide(OverCapVerdict.Choice choice, int allowance, int reach, int blankBooks) {
        return OverCapVerdict.decide(true, choice, allowance, reach, blankBooks,
            new OverCapVerdict.Price(RICH, 100, RICH, 100));
    }

    /** One over-cap level ticked, at depth one: the ordinary shape of an allowed ritual. */
    private static OverCapVerdict.Choice one() {
        return new OverCapVerdict.Choice(1, 1, 1, false, 1);
    }

    @Test
    @DisplayName("allows one over-cap level in a room that can reach it")
    void allowsTheOrdinaryCase() {
        assertEquals(OverCapVerdict.ALLOWED, decide(one()));
    }

    @Test
    @DisplayName("asks for an item before anything else")
    void itemFirst() {
        // Every question after this one is about an item, so a panel with an empty well has exactly one useful
        // sentence and it is not "choose what to pull".
        assertEquals(OverCapVerdict.NOTHING_IN_SLOT,
            OverCapVerdict.decide(false, one(), 0, 0, 0, new OverCapVerdict.Price(0, 100, 0, 100)));
    }

    @Test
    @DisplayName("tells an ordinary item this ritual is not for it, rather than asking it to choose")
    void nothingOverCapBeatsNothingChosen() {
        // The distinction ExtractionVerdict draws between its own pair, for the same reason: a player holding
        // an ordinary pickaxe is not waiting to be told to tick something.
        assertEquals(OverCapVerdict.NOTHING_OVER_CAP,
            decide(new OverCapVerdict.Choice(0, 0, 0, false, 0)));
    }

    @Test
    @DisplayName("names the curse rather than the level, when a cursed over-cap level is ticked")
    void cursedBeatsNotOverCap() {
        // A curse pushed past its own cap is refused by both doors, and only one of the two sentences sends the
        // player anywhere. Section 6 owns curses at every level.
        assertEquals(OverCapVerdict.CURSED,
            decide(new OverCapVerdict.Choice(1, 1, 0, true, 0)));
    }

    @Test
    @DisplayName("refuses a mixed selection")
    void refusesAMixedSelection() {
        // The selection the screen cannot build and a packet can. Charging a ritual price for something
        // ordinary extraction takes for a fraction of it would be the altar quietly overcharging.
        assertEquals(OverCapVerdict.NOT_OVER_CAP,
            decide(new OverCapVerdict.Choice(1, 2, 1, false, 1)));
    }

    @Test
    @DisplayName("offers the unticking before it offers a building project")
    void oneAtATimeBeatsEveryRoomGate() {
        // The one refusal on the list a player fixes without leaving the screen. Telling them to build Braziers
        // when unticking a row would have done is the same mistake as naming a fix that would not have helped.
        OverCapVerdict.Choice two = new OverCapVerdict.Choice(2, 2, 2, false, 9);
        assertEquals(OverCapVerdict.ONE_AT_A_TIME, decide(two, 0, 0, 0));
    }

    @Test
    @DisplayName("names the missing stone before the missing reach")
    void stoneBeforeReach() {
        // Both are about the room, and the stone is the operation's own component -- section 14 gives extraction
        // to the Unbinding Stone. "Build more Braziers" in a room that could not extract at all is a fix that
        // would not have helped.
        assertEquals(OverCapVerdict.NEEDS_UNBINDING_STONE, decide(one(), 0, 0, 16));
    }

    @Test
    @DisplayName("refuses a depth the room cannot reach")
    void refusesOutOfReach() {
        // Section 5's own stated risk: over-cap books bypassing the altar's cost curve by trade. That curve is
        // gated by Brazier reach and by nothing else.
        assertEquals(OverCapVerdict.NEEDS_MORE_BRAZIERS,
            decide(new OverCapVerdict.Choice(1, 1, 1, false, 3), 4, 2, 16));
    }

    @Test
    @DisplayName("lets a room reach exactly as deep as its steps say")
    void reachIsInclusive() {
        // The boundary, asserted rather than assumed: a room whose reach is three takes a depth-three level.
        // An off-by-one here would silently cost every player the top level their room was built for.
        assertEquals(OverCapVerdict.ALLOWED,
            decide(new OverCapVerdict.Choice(1, 1, 1, false, 3), 4, 3, 16));
    }

    @Test
    @DisplayName("refuses a missing blank book before it takes the stake")
    void blankBookBeforePrice() {
        // Asked even though the ritual may fail, and that is the point: a player who won the roll must never
        // then be told the shelves are full. Section 4 is explicit that a full library refuses rather than
        // overflows, so the refusal has to happen before anything is staked.
        assertEquals(OverCapVerdict.NEEDS_BLANK_BOOK, decide(one(), 4, 4, 0));
    }

    @Test
    @DisplayName("says what is true of the room before what is true of the pockets")
    void roomBeforePockets() {
        // The third tier of the precedence rule, inherited from UpgradeVerdict and ExtractionVerdict. A
        // shortfall is the refusal that sounds most like a promise, so it is only useful once everything that
        // is not a shortfall has been ruled out.
        assertEquals(OverCapVerdict.NEEDS_MORE_BRAZIERS,
            OverCapVerdict.decide(true, new OverCapVerdict.Choice(1, 1, 1, false, 3), 4, 1, 16,
                new OverCapVerdict.Price(0, 100, 0, 100)));
    }

    @Test
    @DisplayName("names the essence shortfall before the experience one")
    void essenceBeforeExperience() {
        assertEquals(OverCapVerdict.NOT_ENOUGH_ESSENCE,
            OverCapVerdict.decide(true, one(), 4, 4, 16, new OverCapVerdict.Price(0, 100, 0, 100)));
        assertEquals(OverCapVerdict.NOT_ENOUGH_EXPERIENCE,
            OverCapVerdict.decide(true, one(), 4, 4, 16, new OverCapVerdict.Price(RICH, 100, 0, 100)));
    }
}
