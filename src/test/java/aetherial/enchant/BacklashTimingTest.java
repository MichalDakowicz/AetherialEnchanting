package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Per-enchantment backlash timing, tested without a game.
 *
 * <p>Every case here encodes a <i>rule</i> from section 9 or section 14 rather than a tuning number, because
 * there are no tuning numbers in this class — the backlash chance curve is still-open question 21 and lives
 * elsewhere. What is asserted is the shape the rest of the mod is entitled to rely on: that silence means the
 * safe reading, that a declared danger is not conditional on the level, and that neither answer changes when a
 * ceiling is involved, since a ceiling is not one of the inputs.
 */
class BacklashTimingTest {
    /** A stand-in for any ordinary vanilla enchantment the altar extends. Sharpness' cap, as it happens. */
    private static final int VANILLA_CAP = 5;

    @Nested
    @DisplayName("over-cap timing")
    class OverCapTiming {
        @Test
        @DisplayName("is what an enchantment gets when no datapack says otherwise")
        void isTheDefault() {
            // The safe direction, and the half of this that matters: a missing or half-written entry can only
            // leave an enchantment as vanilla has it, never make one newly dangerous.
            assertEquals(BacklashTiming.OVER_CAP, BacklashTiming.DEFAULT);
        }

        @Test
        @DisplayName("leaves every level vanilla itself grants safe")
        void isSafeUpToTheCap() {
            assertFalse(BacklashTiming.OVER_CAP.canBacklash(1, VANILLA_CAP));
            assertFalse(BacklashTiming.OVER_CAP.canBacklash(VANILLA_CAP, VANILLA_CAP));
        }

        @Test
        @DisplayName("turns dangerous on the first borrowed level and stays so")
        void isDangerousPastTheCap() {
            assertTrue(BacklashTiming.OVER_CAP.canBacklash(VANILLA_CAP + 1, VANILLA_CAP));
            assertTrue(BacklashTiming.OVER_CAP.canBacklash(VANILLA_CAP + 5, VANILLA_CAP));
        }
    }

    @Nested
    @DisplayName("base timing")
    class BaseTiming {
        @Test
        @DisplayName("is dangerous at level one, which is the whole point of declaring it")
        void isDangerousFromTheFirstLevel() {
            // Section 9's backlash-native enchantments. Their cap is irrelevant to the answer, so both a low
            // and a high one are asserted -- this is the case a global "over cap means danger" rule got wrong.
            assertTrue(BacklashTiming.BASE.canBacklash(1, 1));
            assertTrue(BacklashTiming.BASE.canBacklash(1, VANILLA_CAP));
        }

        @Test
        @DisplayName("says no for an enchantment that is not on the item at all")
        void absentEnchantmentIsNotDangerous() {
            // Otherwise section 14's rule -- anything able to backlash needs a Brazier to create or apply --
            // would be demanded by an enchantment nobody has.
            assertFalse(BacklashTiming.BASE.canBacklash(0, VANILLA_CAP));
            assertFalse(BacklashTiming.BASE.canBacklash(-1, VANILLA_CAP));
        }
    }

    @Nested
    @DisplayName("serialized names")
    class SerializedNames {
        @Test
        @DisplayName("round-trip, because a pack that wrote one has to keep loading")
        void roundTrip() {
            for (BacklashTiming timing : BacklashTiming.values()) {
                assertEquals(Optional.of(timing), BacklashTiming.byName(timing.serializedName()));
            }
        }

        @Test
        @DisplayName("refuse a name this version does not know instead of guessing at one")
        void unknownNameIsEmpty() {
            // The codec turns this empty into a load failure on purpose. A typo that silently defaulted would
            // tell a player an enchantment is safe on exactly the items where being wrong costs them the item.
            assertEquals(Optional.empty(), BacklashTiming.byName("allways"));
            assertEquals(Optional.empty(), BacklashTiming.byName(""));
            assertEquals(Optional.empty(), BacklashTiming.byName("BASE"));
        }
    }
}
