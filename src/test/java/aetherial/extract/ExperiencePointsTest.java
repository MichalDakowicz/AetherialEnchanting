package aetherial.extract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Experience as points, tested against vanilla's own well-known totals.
 *
 * <p>Unlike most of this repo's unit tests, these <b>do</b> pin numbers, and that is the point of them.
 * {@link ExperiencePoints#barSize} duplicates a curve the game owns, which was accepted because the game will
 * not answer for any level but the one the player is standing on — so something has to notice if that curve
 * ever moves. These are that something.
 */
class ExperiencePointsTest {
    @Test
    @DisplayName("matches vanilla's bar sizes at both bends")
    void matchesTheCurve() {
        assertEquals(7, ExperiencePoints.barSize(0));
        assertEquals(37, ExperiencePoints.barSize(15), "the first bend is at 15");
        assertEquals(112, ExperiencePoints.barSize(30), "the second bend is at 30");
        assertEquals(121, ExperiencePoints.barSize(31));
    }

    @Test
    @DisplayName("matches the totals every player knows")
    void matchesTheKnownTotals() {
        // The three figures on every wiki page about experience. If one of these ever fails, the altar has
        // started quoting a price against a curve the game no longer uses.
        assertEquals(0, ExperiencePoints.total(0, 0.0F));
        assertEquals(315, ExperiencePoints.total(15, 0.0F));
        assertEquals(1395, ExperiencePoints.total(30, 0.0F));
    }

    @Test
    @DisplayName("counts the part-full bar a player is standing in")
    void countsProgress() {
        // Half of level 10's 27-point bar is 13.5, floored to 13. Floored rather than rounded because rounding
        // up lets a player buy something they cannot pay for and leaves the charge to clamp.
        assertEquals(ExperiencePoints.total(10, 0.0F) + 13, ExperiencePoints.total(10, 0.5F));
    }

    @Test
    @DisplayName("never answers with less for more")
    void risesWithLevel() {
        for (int level = 0; level < 60; level++) {
            assertTrue(ExperiencePoints.total(level + 1, 0.0F) > ExperiencePoints.total(level, 0.0F),
                    "level " + (level + 1) + " came out worth no more than level " + level);
        }
    }

    @Test
    @DisplayName("survives a player who is mid-respawn")
    void copesWithNonsense() {
        // Nothing in the mod can produce these, but this arithmetic runs on a GUI thread while the world is
        // doing whatever it likes, and a crash there would be a worse bug than a wrong number by seven.
        assertEquals(0, ExperiencePoints.total(-3, -1.0F));
        assertEquals(7, ExperiencePoints.barSize(-3));
    }

    @Test
    @DisplayName("puts a points total back on the level it came from")
    void levelForIsTheInverseOfTotal() {
        // The round trip, which is the only way to know the two halves agree. total() is pinned against
        // vanilla's published figures by the cases above; this pins the inverse against total() rather than
        // against a second table nobody would maintain.
        for (int level = 0; level <= 60; level++) {
            assertEquals(level, ExperiencePoints.levelFor(ExperiencePoints.total(level, 0.0F)),
                "a full level " + level + " did not read back as itself");

            // And one point short of the next bar is still this level, which is the boundary the walk is most
            // likely to get wrong by one.
            int justBefore = ExperiencePoints.total(level + 1, 0.0F) - 1;
            assertEquals(level, ExperiencePoints.levelFor(justBefore),
                "one point short of level " + (level + 1) + " did not read as " + level);
        }
    }

    @Test
    @DisplayName("rounds a required balance up to the first whole level that can pay it")
    void requiredLevelIsACeiling() {
        assertEquals(0, ExperiencePoints.levelRequiredFor(0));
        assertEquals(1, ExperiencePoints.levelRequiredFor(1));
        assertEquals(1, ExperiencePoints.levelRequiredFor(7), "an exact boundary stays exact");
        assertEquals(2, ExperiencePoints.levelRequiredFor(8), "one point past it needs the next level");
        assertEquals(30, ExperiencePoints.levelRequiredFor(1395));
    }

    @Test
    @DisplayName("charges a veteran fewer levels than a novice for the same points")
    void theSamePriceIsFewerLevelsHigherUp() {
        // The whole point of showing the price in levels: section 5 charges points so the price is the same
        // wherever a player sits on the curve, and this is what that flatness looks like to the player. A
        // veteran genuinely does give up less of their bar for it.
        int price = 850;
        int novice = ExperiencePoints.total(10, 0.0F);
        int veteran = ExperiencePoints.total(40, 0.0F);

        assertTrue(ExperiencePoints.levelsToSpend(veteran, price)
            < ExperiencePoints.levelsToSpend(novice, price));
    }

    @Test
    @DisplayName("measures the drop in the player's own level, not the size of the price")
    void itIsAFactAboutThePlayerNotThePrice() {
        // levelFor(cost) is a fact about the number; levelsToSpend is a fact about this player paying it. The
        // bars are not the same size, so the two differ -- and only the second is what the panel is claiming.
        int price = 850;
        int veteran = ExperiencePoints.total(40, 0.0F);

        assertNotEquals(ExperiencePoints.levelFor(price), ExperiencePoints.levelsToSpend(veteran, price));

        // Spelled out: paying it from level 40 lands where paying it actually lands.
        assertEquals(40 - ExperiencePoints.levelFor(veteran - price),
            ExperiencePoints.levelsToSpend(veteran, price));
    }

    @Test
    @DisplayName("never reports a negative number of levels")
    void clampsAPriceThePlayerCannotAfford() {
        // Reachable from a candidate row, which is priced whether or not it can be paid for. A negative would
        // render as "-3 levels", which is worse than the overstatement of saying it costs them everything.
        int broke = ExperiencePoints.total(2, 0.0F);
        assertTrue(ExperiencePoints.levelsToSpend(broke, 100_000) >= 0);
        assertEquals(2, ExperiencePoints.levelsToSpend(broke, 100_000));
    }

    @Test
    @DisplayName("costs nothing when nothing is charged")
    void freeIsFree() {
        assertEquals(0, ExperiencePoints.levelsToSpend(ExperiencePoints.total(30, 0.0F), 0));
    }
}
