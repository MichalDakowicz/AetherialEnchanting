package aetherial.essence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The essence curve, tested without a game.
 *
 * <p>The case worth having is the boundary: a bar that reads one level too high at exactly the moment a player
 * fills it is the bug this class's correction loops exist for, and it is invisible in any test that only checks
 * the middle of a level. Every level boundary up to a few hundred is checked from both sides.
 *
 * <p><b>The closed form is checked against a running sum</b>, which is the whole point of having two ways to
 * compute it. The closed form is what ships — it is O(1) and the bar asks every frame — and the sum is the
 * obvious-but-slow version that is hard to get wrong. If they ever disagree, the closed form is the one that is
 * wrong.
 */
class EssenceLevelsTest {
    /** The obvious implementation: add up what each level costs. Slow, and hard to get wrong. */
    private static long summedPointsForLevel(int level) {
        long total = 0;
        for (int l = 0; l < level; l++) {
            total += EssenceLevels.pointsToNext(l);
        }
        return total;
    }

    @Nested
    @DisplayName("the curve")
    class Curve {
        @Test
        @DisplayName("closed form agrees with a running sum at every level up to 400")
        void closedFormMatchesTheSum() {
            // Spans both gear changes several times over. A mismatch here means the closed form's algebra is
            // wrong somewhere, which no gameplay test would ever localise.
            for (int level = 0; level <= 400; level++) {
                assertEquals(summedPointsForLevel(level), EssenceLevels.pointsForLevel(level),
                    "level " + level);
            }
        }

        @Test
        @DisplayName("matches vanilla's own published totals at the gear changes")
        void matchesVanillaAtTheBreaks() {
            // Vanilla's numbers, which is the claim this class makes about itself: 16 costs 352, 17 costs 394,
            // 32 costs 1628. If these drift, essence has stopped being a second experience bar.
            assertEquals(352, EssenceLevels.pointsForLevel(16));
            assertEquals(394, EssenceLevels.pointsForLevel(17));
            assertEquals(1628, EssenceLevels.pointsForLevel(32));
        }

        @Test
        @DisplayName("a level always costs more than the one before it")
        void curveNeverFlattens() {
            for (int level = 1; level <= 400; level++) {
                assertTrue(EssenceLevels.pointsToNext(level) >= EssenceLevels.pointsToNext(level - 1),
                    "level " + level + " cost less than " + (level - 1));
            }
        }
    }

    @Nested
    @DisplayName("reading a bank")
    class Reading {
        @Test
        @DisplayName("an empty bank is level zero with an empty bar")
        void emptyIsZero() {
            assertEquals(0, EssenceLevels.levelFor(0));
            assertEquals(0.0F, EssenceLevels.progress(0));
            assertEquals(0, EssenceLevels.levelFor(-100));
        }

        @Test
        @DisplayName("lands on the right level on both sides of every boundary")
        void boundariesAreExact() {
            // The case the correction loops exist for. One point short of a level must still read as the level
            // below, and exactly on it must read as the new one -- a float square root alone gets this wrong
            // somewhere above 100 and nobody would find it by playing.
            for (int level = 1; level <= 400; level++) {
                long exact = EssenceLevels.pointsForLevel(level);
                assertEquals(level, EssenceLevels.levelFor(exact), "exactly on level " + level);
                assertEquals(level - 1, EssenceLevels.levelFor(exact - 1), "one short of level " + level);
            }
        }

        @Test
        @DisplayName("a bank exactly on a boundary has started the next level, not finished the last")
        void progressResetsOnTheBoundary() {
            long exact = EssenceLevels.pointsForLevel(10);
            assertEquals(0.0F, EssenceLevels.progress(exact));
            assertTrue(EssenceLevels.progress(exact - 1) > 0.9F, "the point before a level should read nearly full");
        }

        @Test
        @DisplayName("progress never reaches one, so a full bar never sits still")
        void progressNeverReachesOne() {
            for (int level = 0; level < 60; level++) {
                long justUnder = EssenceLevels.pointsForLevel(level + 1) - 1;
                assertTrue(EssenceLevels.progress(justUnder) < 1.0F, "level " + level);
            }
        }

        @Test
        @DisplayName("an absurd bank still reads a level rather than hanging or overflowing")
        void hugeBankIsFine() {
            // Integer.MAX_VALUE of essence is not reachable in play, but it is reachable by command, and the
            // bar is drawn every frame -- so this must be fast and must not overflow.
            int level = EssenceLevels.levelFor(Integer.MAX_VALUE);
            assertTrue(level > 0, "a huge bank read as level " + level);
            assertTrue(EssenceLevels.pointsForLevel(level) <= Integer.MAX_VALUE);
        }
    }

    @Nested
    @DisplayName("granting and setting levels")
    class Granting {
        @Test
        @DisplayName("adding a level keeps progress through it")
        void addingKeepsProgress() {
            // Vanilla's behaviour for giveExperienceLevels, and the only one that does not surprise: halfway
            // through a level plus one level should land halfway through the next, not at its start.
            long halfwayThroughFive =
                EssenceLevels.pointsForLevel(5) + EssenceLevels.pointsToNext(5) / 2;
            long granted = EssenceLevels.withLevelsAdded(halfwayThroughFive, 1);

            assertEquals(6, EssenceLevels.levelFor(granted));
            float before = EssenceLevels.progress(halfwayThroughFive);
            float after = EssenceLevels.progress(granted);
            assertTrue(Math.abs(before - after) < 0.05F,
                "progress moved from " + before + " to " + after);
        }

        @Test
        @DisplayName("adding and then removing a level returns roughly where it started")
        void addThenRemoveRoundTrips() {
            // The property keeping progress buys: repeated grants and revocations must not shave the remainder
            // off each time, which is what a truncating implementation would do.
            long start = EssenceLevels.pointsForLevel(9) + EssenceLevels.pointsToNext(9) / 3;
            long there = EssenceLevels.withLevelsAdded(start, 1);
            long back = EssenceLevels.withLevelsAdded(there, -1);

            assertEquals(EssenceLevels.levelFor(start), EssenceLevels.levelFor(back));
            assertTrue(Math.abs(EssenceLevels.progress(start) - EssenceLevels.progress(back)) < 0.05F);
        }

        @Test
        @DisplayName("removing more levels than are held empties the bank rather than going negative")
        void removingPastZeroEmpties() {
            assertEquals(0, EssenceLevels.withLevelsAdded(EssenceLevels.pointsForLevel(3), -99));
        }

        @Test
        @DisplayName("setting a level lands exactly on its start, keeping no progress")
        void settingKeepsNoProgress() {
            // Distinct from adding on purpose: "set to level seven" names a place, and landing a little past it
            // would be answering a different question.
            long set = EssenceLevels.atLevel(7);
            assertEquals(EssenceLevels.pointsForLevel(7), set);
            assertEquals(7, EssenceLevels.levelFor(set));
            assertEquals(0.0F, EssenceLevels.progress(set));
        }

        @Test
        @DisplayName("setting a negative level is the same as setting zero")
        void negativeLevelIsZero() {
            assertEquals(0, EssenceLevels.atLevel(-5));
        }
    }

    @Nested
    @DisplayName("dying")
    class Dying {
        @Test
        @DisplayName("scatters seven a level, capped")
        void sevenALevelCapped() {
            long atLevelFive = EssenceLevels.pointsForLevel(5);
            assertEquals(5 * EssenceLevels.DROP_PER_LEVEL, EssenceLevels.dropOnDeath(atLevelFive));

            // Deep enough that seven a level would be far past the cap.
            assertEquals(EssenceLevels.MAX_DROP, EssenceLevels.dropOnDeath(EssenceLevels.pointsForLevel(60)));
        }

        @Test
        @DisplayName("never scatters more than the player actually has")
        void neverScattersMoreThanHeld() {
            // Not vanilla's problem, because it computes from a level it is clearing. This computes from a
            // total, so the clause has to be here or a death could hand out essence nobody had.
            for (long total = 0; total < 200; total++) {
                assertTrue(EssenceLevels.dropOnDeath(total) <= total, "a bank of " + total);
            }
        }

        @Test
        @DisplayName("an empty bank scatters nothing")
        void emptyScattersNothing() {
            assertEquals(0, EssenceLevels.dropOnDeath(0));
        }
    }

    @Test
    @DisplayName("charges a rich player fewer levels than a poor one for the same points")
    void theSamePriceIsFewerLevelsHigherUp() {
        // Why the altar shows a price this way at all: it charges a flat number of points so the cost is the
        // same wherever a player sits on the curve, and this is what that flatness looks like to the player.
        // The twin of the assertion in ExperiencePointsTest, and it has to hold for both currencies or the two
        // halves of one price line would be scaled differently.
        int price = 200;
        long poor = EssenceLevels.pointsForLevel(10);
        long rich = EssenceLevels.pointsForLevel(50);

        assertTrue(EssenceLevels.levelsToSpend(rich, price) < EssenceLevels.levelsToSpend(poor, price));
    }

    @Test
    @DisplayName("rounds a required balance up to the first whole level that can pay it")
    void requiredLevelIsACeiling() {
        assertEquals(0, EssenceLevels.levelRequiredFor(0));
        assertEquals(1, EssenceLevels.levelRequiredFor(1));
        assertEquals(1, EssenceLevels.levelRequiredFor(7), "an exact boundary stays exact");
        assertEquals(2, EssenceLevels.levelRequiredFor(8), "one point past it needs the next level");
        assertEquals(31, EssenceLevels.levelRequiredFor(1507));
    }

    @Test
    @DisplayName("measures the drop in the player's own level, not the size of the price")
    void itIsAFactAboutThePlayerNotThePrice() {
        // levelFor(cost) is a fact about the number; levelsToSpend is a fact about this player paying it. The
        // levels are not the same size -- which is the whole reason this curve was copied from vanilla's.
        int price = 200;
        long rich = EssenceLevels.pointsForLevel(50);

        assertEquals(50 - EssenceLevels.levelFor(rich - price), EssenceLevels.levelsToSpend(rich, price));
    }

    @Test
    @DisplayName("never reports a negative number of levels")
    void clampsAPriceThePlayerCannotAfford() {
        // Reachable from a candidate row, which is priced whether or not it can be paid for. A negative would
        // render as "-3", which is worse than the overstatement of saying it costs them everything.
        long broke = EssenceLevels.pointsForLevel(3);
        assertTrue(EssenceLevels.levelsToSpend(broke, 1_000_000) >= 0);
        assertEquals(3, EssenceLevels.levelsToSpend(broke, 1_000_000));
    }

    @Test
    @DisplayName("costs nothing when nothing is charged")
    void freeIsFree() {
        assertEquals(0, EssenceLevels.levelsToSpend(EssenceLevels.pointsForLevel(30), 0));
    }

    @Test
    @DisplayName("costs a bank of nothing nothing, rather than going under")
    void anEmptyBankIsNotNegative() {
        assertEquals(0, EssenceLevels.levelsToSpend(0, 500));
    }
}
