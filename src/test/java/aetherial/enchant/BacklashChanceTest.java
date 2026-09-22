package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The backlash curve, tested without a game.
 *
 * <p>The constants in {@link BacklashChance} are provisional — still-open questions 21, 22 and the tail of 23 —
 * so almost nothing here asserts a number. What is asserted are the <i>rules</i> the rest of the mod is
 * entitled to rely on when those numbers are retuned: that a deeper item is never safer, that the worst state
 * the mod can put an item in still lets it work occasionally, and that a backlash-native enchantment at level
 * one is dangerous at all. A test that pinned the numbers would fail the moment the questions were answered,
 * which is the opposite of useful.
 */
class BacklashChanceTest {
    /**
     * No Grounding on the item — what every case below except the grounding ones is about.
     *
     * <p>Named rather than written as a bare zero at ten call sites, because a literal there would read as
     * "some level" and the whole point of these cases is that they are the curve on its own.
     */
    private static final int NONE = 0;

    @Nested
    @DisplayName("the curve")
    class Curve {
        @Test
        @DisplayName("gives a backlash-native enchantment at level one a real chance")
        void hasAFloor() {
            // Depth zero is not a mistake here: section 9's Siphon, Echo, Arcing and Stasis declare
            // BacklashTiming.BASE and are dangerous at levels vanilla itself would grant. A curve that was
            // purely a multiple of depth would make declaring them dangerous mean nothing.
            assertTrue(BacklashChance.chance(0, false, NONE) > 0.0);
        }

        @Test
        @DisplayName("never lets a deeper level be safer than a shallower one")
        void risesWithDepth() {
            for (int depth = 0; depth < 20; depth++) {
                assertTrue(BacklashChance.chance(depth + 1, false, NONE) >= BacklashChance.chance(depth, false, NONE),
                        "depth " + (depth + 1) + " came out safer than depth " + depth);
            }
        }

        @Test
        @DisplayName("treats a negative depth as no depth rather than as a discount")
        void clampsNegativeDepth() {
            // OverCap.depthPastCap never returns one, but this is the class a tuning pass edits, and a negative
            // depth subtracting from the floor would silently make an enchantment safe rather than throwing.
            assertEquals(BacklashChance.chance(0, false, NONE), BacklashChance.chance(-3, false, NONE));
        }

        @Test
        @DisplayName("never reaches certainty, however deep")
        void staysBelowCertainty() {
            assertTrue(BacklashChance.chance(1000, false, NONE) <= BacklashChance.MAX_CHANCE);
            assertTrue(BacklashChance.MAX_CHANCE < 1.0);
        }
    }

    @Nested
    @DisplayName("at zero integrity")
    class Depleted {
        @Test
        @DisplayName("is worse than the same item with integrity left")
        void isWorseThanHavingAPool() {
            assertTrue(BacklashChance.chance(1, true, NONE) > BacklashChance.chance(1, false, NONE));
        }

        @Test
        @DisplayName("still lets the item work occasionally")
        void leavesTheItemUsable() {
            // Section 8 is explicit that this is what separates the zero state from breaking: walking home on a
            // hardly-usable pickaxe has to be slow and infuriating and entirely possible. A chance of one would
            // make the item a brick under a different name.
            assertTrue(BacklashChance.chance(0, true, NONE) < 1.0);
            assertTrue(BacklashChance.chance(1000, true, NONE) < 1.0);
        }

        @Test
        @DisplayName("is never kinder to a deeply borrowed item than to a shallow one")
        void keepsDepthMeaningful() {
            // The middle reading of what still-open 21 leaves open. Whether the zero state is flat or keeps
            // scaling is not settled; that it must not invert is, because an item that got safer by being
            // pushed further would be a rule nobody could explain.
            for (int depth = 0; depth < 20; depth++) {
                assertTrue(BacklashChance.chance(depth + 1, true, NONE) >= BacklashChance.chance(depth, true, NONE));
            }
        }
    }

    @Nested
    @DisplayName("firing")
    class Fires {
        @Test
        @DisplayName("is decided by the roll landing under the chance")
        void comparesRollToChance() {
            assertTrue(BacklashChance.fires(0.5, 0.49));
            assertFalse(BacklashChance.fires(0.5, 0.5));
            assertFalse(BacklashChance.fires(0.5, 0.51));
        }

        @Test
        @DisplayName("never happens on a chance of nothing")
        void neverFiresOnZero() {
            // Unreachable while BASE_CHANCE is positive. It is asserted anyway because the thing being
            // protected is "an enchantment that cannot backlash never does", and that has to survive the floor
            // being tuned away.
            assertFalse(BacklashChance.fires(0.0, 0.0));
        }
    }

    @Nested
    @DisplayName("the combined chance a surface states")
    class AnyOf {
        @Test
        @DisplayName("is nothing when the item carries nothing dangerous")
        void isZeroForNoChances() {
            assertEquals(0.0, BacklashChance.anyOf());
        }

        @Test
        @DisplayName("is the chance itself when only one enchantment can backlash")
        void passesASingleChanceThrough() {
            assertEquals(0.3, BacklashChance.anyOf(0.3), 1.0e-9);
        }

        @Test
        @DisplayName("makes two borrowed enchantments more dangerous than either alone")
        void compoundsIndependentChances() {
            // The reason this function exists: a player shown only the larger of the two would be told
            // something false about the item they are about to swing.
            assertEquals(0.51, BacklashChance.anyOf(0.3, 0.3), 1.0e-9);
            assertTrue(BacklashChance.anyOf(0.3, 0.3) > 0.3);
        }

        @Test
        @DisplayName("does not depend on the order the enchantments were found in")
        void isOrderIndependent() {
            // The enchantment component iterates a hash map, so the order is not a thing this mod controls. A
            // displayed number that changed between two reads of the same item would read as a bug.
            assertEquals(BacklashChance.anyOf(0.1, 0.4, 0.2), BacklashChance.anyOf(0.4, 0.2, 0.1), 1.0e-9);
        }

        @Test
        @DisplayName("stays under certainty however many enchantments an item carries")
        void staysBelowCertainty() {
            double[] many = new double[64];
            java.util.Arrays.fill(many, 0.9);
            assertTrue(BacklashChance.anyOf(many) <= BacklashChance.MAX_CHANCE);
        }
    }

    @Nested
    @DisplayName("the drain")
    class Drain {
        @Test
        @DisplayName("actually costs something")
        void isPositive() {
            // The whole of section 8's first consequence. A drain of zero would make integrity decorative and
            // the zero state unreachable, which is a failure no other test here would catch.
            assertTrue(BacklashChance.DRAIN_PER_BACKLASH > 0);
        }
    }

    @Nested
    @DisplayName("grounding")
    class Grounding {
        /** The level this mod's own enchantments cap at, so the strongest Grounding a player can actually hold. */
        private static final int FULL = 3;

        @Test
        @DisplayName("changes nothing at all when the item does not carry it")
        void isAbsentByDefault() {
            // Every other test in this class passes NONE, so if this were not exactly true they would all be
            // testing a slightly different curve than the one the mod shipped before the stabiliser existed.
            for (int depth = 0; depth < 12; depth++) {
                assertEquals(BacklashChance.chance(depth, false, NONE),
                        BacklashChance.chance(depth, false, NONE) * BacklashChance.groundingFactor(0, false));
            }
            assertEquals(1.0, BacklashChance.groundingFactor(0, false));
            assertEquals(1.0, BacklashChance.groundingFactor(-2, true));
        }

        @Test
        @DisplayName("makes every level of borrowing less likely to bite")
        void lowersTheCurve() {
            for (int depth = 0; depth < 12; depth++) {
                assertTrue(BacklashChance.chance(depth, false, 1) < BacklashChance.chance(depth, false, NONE),
                        "depth " + depth + " was no safer with a stabiliser on it");
            }
        }

        @Test
        @DisplayName("is worth more the more of it you carry")
        void rewardsLevels() {
            for (int level = 0; level < 8; level++) {
                assertTrue(BacklashChance.groundingFactor(level + 1, false)
                                <= BacklashChance.groundingFactor(level, false),
                        "level " + (level + 1) + " left more danger than level " + level);
            }
        }

        @Test
        @DisplayName("never makes an item safe, however much of it is stacked on")
        void neverReachesImmunity() {
            // The mirror of the curve's own "never reaches certainty". An item that cannot backlash is an item
            // with nothing borrowed on it, and a stabiliser that could get there would end the mod's argument.
            assertTrue(BacklashChance.groundingFactor(1000, false) >= BacklashChance.MIN_GROUNDING_FACTOR);
            assertTrue(BacklashChance.chance(0, false, 1000) > 0.0);
            assertTrue(BacklashChance.chance(9, true, 1000) > 0.0);
        }

        @Test
        @DisplayName("still helps at zero integrity, and helps less")
        void isWeakerOnADryPool() {
            // The user's answer to still-open 25's tail, and it is two claims, so it is two assertions. Helping
            // at all is what lets the altar describe the enchantment honestly; helping less is what stops a
            // stabiliser turning a dry pool into something a player can ignore.
            assertTrue(BacklashChance.chance(0, true, FULL) < BacklashChance.chance(0, true, NONE));
            assertTrue(BacklashChance.groundingFactor(FULL, true) > BacklashChance.groundingFactor(FULL, false));
        }

        @Test
        @DisplayName("leaves a dry pool worse than a full one, at every level of it")
        void doesNotInvertTheZeroState() {
            // The one way this term could have broken something that was already true: if grounding were
            // applied before the depleted floor, or with the same strength, a heavily stabilised item could
            // come out safer at zero integrity than an unstabilised one with a full pool. The pool has to stay
            // the thing that matters.
            for (int level = 0; level <= 8; level++) {
                assertTrue(BacklashChance.chance(0, true, level) >= BacklashChance.chance(0, false, level),
                        "level " + level + " made running dry an improvement");
            }
        }
    }
}
