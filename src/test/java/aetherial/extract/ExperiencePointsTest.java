package aetherial.extract;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
