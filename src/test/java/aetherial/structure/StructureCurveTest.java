package aetherial.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The structure arithmetic, tested without a game.
 *
 * <p>The cases worth having here are the ones that encode a <i>rule</i> rather than a number, because the
 * numbers are still-open questions 11 and 13 and will be retuned. A test asserting that one Brazier reaches
 * exactly one step would have to be rewritten the day the exponent changes; a test asserting that the marginal
 * return always shrinks, or that a dimmed component never reaches zero, is the rule itself and should survive
 * every retune. Where an exact figure is asserted, it is asserted against the provisional exponent by name so
 * the reason for the churn is visible when it happens.
 */
class StructureCurveTest {
    private static final double EPSILON = 1.0e-9;

    @Nested
    @DisplayName("weigh")
    class Weigh {
        @Test
        @DisplayName("leaves a wholly unobstructed component at its full weight")
        void clearComponentKeepsFullWeight() {
            assertEquals(1.0, StructureCurve.weigh(1.0), EPSILON);
        }

        @Test
        @DisplayName("dims a component but never disables it, however buried it is")
        void obstructionNeverDisables() {
            // The rule of section 2, and the one that separates this from vanilla's bookshelf line-of-sight
            // check. A component walled in on every side still counts, for the least.
            assertTrue(StructureCurve.weigh(0.0) > 0.0);
            assertEquals(StructureCurve.MIN_WEIGHT, StructureCurve.weigh(-5.0), EPSILON);
        }

        @Test
        @DisplayName("treats an unmeasurable component as fully dimmed rather than as absent")
        void unmeasurableFallsToTheFloor() {
            assertEquals(StructureCurve.MIN_WEIGHT, StructureCurve.weigh(Double.NaN), EPSILON);
        }

        @Test
        @DisplayName("clamps a scan artefact above one back to one")
        void clampsAboveOne() {
            assertEquals(1.0, StructureCurve.weigh(1.2), EPSILON);
        }
    }

    @Nested
    @DisplayName("effectiveCount")
    class EffectiveCount {
        @Test
        @DisplayName("makes two half-dimmed components worth exactly one clear one")
        void twoHalvesMakeAWhole() {
            // The sentence the summing order exists to make true, and the one a player can be told.
            assertEquals(StructureCurve.effectiveCount(1.0), StructureCurve.effectiveCount(0.5, 0.5), EPSILON);
        }

        @Test
        @DisplayName("does not depend on the order the scan happened to find components in")
        void isOrderFree() {
            assertEquals(StructureCurve.effectiveCount(1.0, 0.4, 0.7),
                    StructureCurve.effectiveCount(0.7, 1.0, 0.4), EPSILON);
        }

        @Test
        @DisplayName("is zero for an empty room")
        void emptyRoomIsZero() {
            assertEquals(0.0, StructureCurve.effectiveCount(), EPSILON);
        }
    }

    @Nested
    @DisplayName("strength")
    class Strength {
        @Test
        @DisplayName("gives one clear component exactly one unit, so the curve starts where counting does")
        void oneComponentIsOneUnit() {
            assertEquals(1.0, StructureCurve.strength(1.0), EPSILON);
        }

        @Test
        @DisplayName("is zero for an empty room and for a nonsensical negative count")
        void emptyAndNegativeAreZero() {
            assertEquals(0.0, StructureCurve.strength(0.0), EPSILON);
            assertEquals(0.0, StructureCurve.strength(-3.0), EPSILON);
        }

        @Test
        @DisplayName("keeps growing forever — there is no cap to build to and stop")
        void neverCaps() {
            // Section 2 requires both this and the shrinking marginal below; a saturating curve would satisfy
            // the second and fail this one, which is why the pair is tested together.
            assertTrue(StructureCurve.strength(1_000_000.0) > StructureCurve.strength(1_000.0));
        }

        @Test
        @DisplayName("adds less for every further component, forever")
        void marginalAlwaysShrinks() {
            double previous = Double.MAX_VALUE;
            for (int count = 0; count < 200; count++) {
                double gain = StructureCurve.strength(count + 1.0) - StructureCurve.strength(count);
                assertTrue(gain > 0.0, "component " + (count + 1) + " must still add something");
                assertTrue(gain < previous, "component " + (count + 1) + " must add less than the last");
                previous = gain;
            }
        }

        @Test
        @DisplayName("refuses to go linear even if the exponent is misconfigured to one")
        void clampsAMisconfiguredExponent() {
            // Still-open 11 will make this a config value. A typo there must not be able to rewrite the mod's
            // central rule, so the marginal has to keep shrinking whatever is passed in.
            double first = StructureCurve.strength(2.0, 5.0) - StructureCurve.strength(1.0, 5.0);
            double later = StructureCurve.strength(9.0, 5.0) - StructureCurve.strength(8.0, 5.0);
            assertTrue(later < first, "a misconfigured exponent must still diminish");
        }
    }

    @Nested
    @DisplayName("steps and countForStep")
    class Steps {
        @Test
        @DisplayName("floors, because a capability a room has most of is one it does not have")
        void floorsRatherThanRounds() {
            // Just short of the count that earns step 2 at the provisional exponent, so the room has 1.
            assertEquals(1, StructureCurve.steps(StructureCurve.countForStep(2) - EPSILON));
        }

        @Test
        @DisplayName("round-trips against countForStep, so the GUI panel and the altar cannot disagree")
        void roundTripsWithItsInverse() {
            // The panel tells a player what to build from countForStep and the altar decides what they may do
            // from steps. If these two ever disagreed the mod would promise a capability it then refused.
            for (int step = 1; step <= 12; step++) {
                assertEquals(step, StructureCurve.steps(StructureCurve.countForStep(step)),
                        "step " + step + " must be reached by exactly the count it asks for");
            }
        }

        @Test
        @DisplayName("asks for nothing to reach a step a room already has by existing")
        void stepZeroCostsNothing() {
            assertEquals(0.0, StructureCurve.countForStep(0), EPSILON);
            assertEquals(0.0, StructureCurve.countForStep(-2), EPSILON);
        }

        @Test
        @DisplayName("asks for the square of the step at the provisional exponent")
        void squareRuleHoldsAtTheProvisionalExponent() {
            // Tied to DIMINISHING_EXPONENT by name: when still-open 11 is answered this is the test that is
            // expected to change, and the failure should read as a retune rather than as a broken curve.
            assertEquals(0.5, StructureCurve.DIMINISHING_EXPONENT, EPSILON);
            assertEquals(4.0, StructureCurve.countForStep(2), EPSILON);
            assertEquals(9.0, StructureCurve.countForStep(3), EPSILON);
        }
    }

    @Nested
    @DisplayName("marginal")
    class Marginal {
        @Test
        @DisplayName("is worth less in a room that already has plenty")
        void shrinksWithWhatIsAlreadyBuilt() {
            assertTrue(StructureCurve.marginal(9.0) < StructureCurve.marginal(1.0));
        }

        @Test
        @DisplayName("is still worth something in a room that has a great deal")
        void neverReachesNothing() {
            assertTrue(StructureCurve.marginal(500.0) > 0.0);
        }
    }

    @Nested
    @DisplayName("capacity")
    class Capacity {
        @Test
        @DisplayName("is linear, so a player can count shelves and know what they hold")
        void isLinearInComponents() {
            // Section 14. Written first as a deliberate exception to the diminishing curve above; the user
            // then settled that it is not an exception at all, because storage is not the kind of quantity
            // the curve is about.
            assertEquals(60, StructureCurve.capacity(6, 10));
            assertEquals(2 * StructureCurve.capacity(3, 10), StructureCurve.capacity(6, 10));
        }

        @Test
        @DisplayName("ignores obstruction entirely — a walled-in shelf holds its full share")
        void isUnaffectedByObstruction() {
            // The settled rule, and the reason it is worth a test with no assertion about weights in it:
            // the protection is the *shape of the signature*. capacity takes a count, so a future refactor
            // that unified the two curves would have to change this call to break the rule, and changing
            // this call fails here. Three of these six shelves are buried and the library does not care.
            double buried = StructureCurve.effectiveCount(1.0, 1.0, 1.0, 0.0, 0.0, 0.0);
            assertTrue(buried < 6.0, "the weighed count is genuinely reduced by obstruction");
            assertEquals(60, StructureCurve.capacity(6, 10), "but capacity counts all six shelves whole");
        }

        @Test
        @DisplayName("is nothing when there is nothing to hold it")
        void emptyIsZero() {
            assertEquals(0, StructureCurve.capacity(0, 10));
            assertEquals(0, StructureCurve.capacity(6, 0));
            assertEquals(0, StructureCurve.capacity(-6, 10));
        }

        @Test
        @DisplayName("saturates instead of overflowing into a negative library")
        void saturatesRatherThanOverflowing() {
            // A player controls the block count and a datapack controls the per-shelf figure, so the product
            // is reachable. An overflow here would not read as "too many shelves"; it would read as a library
            // that silently went negative.
            assertEquals(Integer.MAX_VALUE, StructureCurve.capacity(Integer.MAX_VALUE, 64));
        }
    }
}
