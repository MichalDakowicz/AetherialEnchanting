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
}
