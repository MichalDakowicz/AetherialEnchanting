package aetherial.essence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * What a kill is worth, tested without a game.
 *
 * <p>The case this exists for is the small one: at a fraction of a point per experience, <b>a chicken is worth
 * less than one whole point of essence</b>, and integer arithmetic would floor that to nothing forever. A player
 * who killed nothing but chickens would bank nothing and have no way to find out why — which is exactly the
 * dead-end section 10 forbids. Everything else here is arithmetic; that one is the rule.
 *
 * <p>The rate itself is provisional (still-open 5), so nothing below asserts a particular balance figure except
 * where the rate is what is under test. The cases are written against {@link EssenceGain#PER_EXPERIENCE} rather
 * than against {@code 0.25}, so retuning it does not turn these red.
 */
class EssenceGainTest {
    /** A roll that always loses the fractional coin, so only the whole part is banked. */
    private static final double NEVER = 0.999_999;

    /** A roll that always wins it. Zero rather than a small number: the test is {@code roll < fraction}. */
    private static final double ALWAYS = 0.0;

    @Nested
    @DisplayName("a kill worth nothing")
    class Worthless {
        @Test
        @DisplayName("banks nothing, however the roll lands")
        void banksNothing() {
            // A mob killed in a way that drops no experience is not a source at all, so neither roll matters.
            assertEquals(0, EssenceGain.forExperience(0, ALWAYS));
            assertEquals(0, EssenceGain.forExperience(0, NEVER));
        }

        @Test
        @DisplayName("a negative experience value banks nothing rather than debiting")
        void negativeBanksNothing() {
            // Another mod can set the dropped experience to anything through the same event we read.
            assertEquals(0, EssenceGain.forExperience(-40, ALWAYS));
        }
    }

    @Nested
    @DisplayName("a kill worth less than one whole point")
    class SubWhole {
        @Test
        @DisplayName("still banks something when the fraction lands")
        void payableOnAGoodRoll() {
            // The case the class exists for. One experience at a quarter-point is 0.25 of an essence: floored,
            // that is nothing, forever, for every small mob in the game.
            int small = 1;
            assertTrue(small * EssenceGain.PER_EXPERIENCE < 1.0,
                "this case is only meaningful while one experience is worth less than one essence");
            assertEquals(1, EssenceGain.forExperience(small, ALWAYS));
        }

        @Test
        @DisplayName("banks nothing on a bad roll, which is what makes it a chance and not a floor")
        void nothingOnABadRoll() {
            assertEquals(0, EssenceGain.forExperience(1, NEVER));
        }
    }

    @Nested
    @DisplayName("a kill worth whole points")
    class WholePoints {
        @Test
        @DisplayName("banks the whole part with no fraction to gamble")
        void exactMultipleIsCertain() {
            // Four experience at a quarter-point is exactly one, so both rolls have to agree -- a fraction of
            // zero must not become a free extra point on a lucky roll.
            int exact = (int) Math.round(1.0 / EssenceGain.PER_EXPERIENCE);
            assertEquals(1, EssenceGain.forExperience(exact, ALWAYS));
            assertEquals(1, EssenceGain.forExperience(exact, NEVER));
        }

        @Test
        @DisplayName("scales with what the kill was worth")
        void scalesWithExperience() {
            // Riding vanilla's own experience number is the decision here: a boss is worth orders of magnitude
            // more than a chicken with no per-mob table of this mod's own.
            int small = EssenceGain.forExperience(20, NEVER);
            int large = EssenceGain.forExperience(2000, NEVER);
            assertTrue(large > small * 50, "a kill worth a hundred times more banked " + large + " against " + small);
        }
    }
}
