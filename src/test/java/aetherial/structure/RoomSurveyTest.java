package aetherial.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * What a scan adds up to, tested without a game.
 *
 * <p>The case that earns this file is {@link Storage}: section 2 and section 14 disagreed once about whether
 * obstruction dims a shelf, and the answer — it does not, because storage is not that kind of quantity — is
 * invisible in code unless something asserts it. A dimmed library would be a bug a player reports as "my
 * books vanished when I put a torch up".
 */
class RoomSurveyTest {
    @Nested
    @DisplayName("an empty room")
    class Empty {
        @Test
        @DisplayName("answers zero for everything rather than throwing")
        void answersZero() {
            RoomSurvey survey = RoomSurvey.empty();
            assertEquals(0, survey.count(ComponentRole.BRAZIER));
            assertEquals(0.0, survey.strength(ComponentRole.BRAZIER));
            assertEquals(0, survey.steps(ComponentRole.BRAZIER));
            assertFalse(survey.has(ComponentRole.BRAZIER));
        }
    }

    @Nested
    @DisplayName("power")
    class Power {
        @Test
        @DisplayName("is dimmed by obstruction")
        void obstructionCosts() {
            RoomSurvey clear = RoomSurvey.builder().add(ComponentRole.BRAZIER, 1.0).build();
            RoomSurvey dimmed = RoomSurvey.builder().add(ComponentRole.BRAZIER, 0.5).build();
            assertTrue(dimmed.strength(ComponentRole.BRAZIER) < clear.strength(ComponentRole.BRAZIER));
        }

        @Test
        @DisplayName("counts a dimmed component at full in the plain count")
        void countIsUndimmed() {
            // The count is what a player gets by looking round the room, so it must not quietly become a
            // weighted figure -- "I have four braziers" has to stay true however they are placed.
            RoomSurvey survey = RoomSurvey.builder()
                .add(ComponentRole.BRAZIER, 0.25)
                .add(ComponentRole.BRAZIER, 1.0)
                .build();
            assertEquals(2, survey.count(ComponentRole.BRAZIER));
        }

        @Test
        @DisplayName("makes two half-dimmed components worth one clear one")
        void weightsSumBeforeTheCurve() {
            // The sentence StructureCurve was shaped to make exactly true, and the reason weights are summed
            // before the curve instead of each being curved and then added.
            RoomSurvey two = RoomSurvey.builder()
                .add(ComponentRole.BRAZIER, 0.5)
                .add(ComponentRole.BRAZIER, 0.5)
                .build();
            RoomSurvey one = RoomSurvey.builder().add(ComponentRole.BRAZIER, 1.0).build();
            assertEquals(one.effectiveCount(ComponentRole.BRAZIER), two.effectiveCount(ComponentRole.BRAZIER), 1.0e-9);
        }

        @Test
        @DisplayName("does not depend on the order the scan found things in")
        void isOrderIndependent() {
            RoomSurvey a = RoomSurvey.builder()
                .add(ComponentRole.PEDESTAL, 0.2).add(ComponentRole.PEDESTAL, 1.0).add(ComponentRole.PEDESTAL, 0.6)
                .build();
            RoomSurvey b = RoomSurvey.builder()
                .add(ComponentRole.PEDESTAL, 1.0).add(ComponentRole.PEDESTAL, 0.6).add(ComponentRole.PEDESTAL, 0.2)
                .build();
            assertEquals(a.effectiveCount(ComponentRole.PEDESTAL), b.effectiveCount(ComponentRole.PEDESTAL), 1.0e-9);
        }

        @Test
        @DisplayName("keeps roles apart, so a hall of candles is not a brazier")
        void rolesDoNotMix() {
            // Section 14's whole progression rests on this: ambience makes rituals better but unlocks nothing,
            // so no amount of it may show up as power.
            RoomSurvey survey = RoomSurvey.builder()
                .add(ComponentRole.AMBIENCE, 1.0)
                .add(ComponentRole.AMBIENCE, 1.0)
                .build();
            assertEquals(0, survey.count(ComponentRole.BRAZIER));
            assertEquals(0.0, survey.strength(ComponentRole.BRAZIER));
            assertTrue(survey.strength(ComponentRole.AMBIENCE) > 0.0);
        }
    }

    @Nested
    @DisplayName("storage")
    class Storage {
        @Test
        @DisplayName("is never dimmed, however obstructed the shelf")
        void obstructionDoesNotShrinkALibrary() {
            // The decision this file exists for. A shelf always stores what it stores; a library that shrank
            // because somebody hung a lantern would be incomprehensible, and "some of your books are now
            // inaccessible" has no good reading.
            RoomSurvey clear = RoomSurvey.builder().add(ComponentRole.SHELF, 1.0).build();
            RoomSurvey buried = RoomSurvey.builder().add(ComponentRole.SHELF, 0.1).build();
            assertEquals(clear.capacity(ComponentRole.SHELF, 12), buried.capacity(ComponentRole.SHELF, 12));
        }

        @Test
        @DisplayName("is linear, so a player can count shelves and know the number")
        void isLinearInComponents() {
            RoomSurvey three = RoomSurvey.builder()
                .add(ComponentRole.SHELF, 1.0).add(ComponentRole.SHELF, 1.0).add(ComponentRole.SHELF, 1.0)
                .build();
            assertEquals(36, three.capacity(ComponentRole.SHELF, 12));
        }
    }

    @Nested
    @DisplayName("asking the wrong curve")
    class WrongCurve {
        @Test
        @DisplayName("refuses power of a storage role rather than answering")
        void strengthOfAShelfThrows() {
            RoomSurvey survey = RoomSurvey.builder().add(ComponentRole.SHELF, 1.0).build();
            assertThrows(IllegalArgumentException.class, () -> survey.strength(ComponentRole.SHELF));
            assertThrows(IllegalArgumentException.class, () -> survey.steps(ComponentRole.SHELF));
        }

        @Test
        @DisplayName("refuses capacity of a power role rather than answering")
        void capacityOfABrazierThrows() {
            RoomSurvey survey = RoomSurvey.builder().add(ComponentRole.BRAZIER, 1.0).build();
            assertThrows(IllegalArgumentException.class, () -> survey.capacity(ComponentRole.BRAZIER, 12));
        }
    }
}
