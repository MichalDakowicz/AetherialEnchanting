package aetherial.tooltip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import aetherial.AeColours;
import aetherial.enchant.EnchantmentProfile;

/**
 * The tooltip tint, tested without a game.
 *
 * <p>Almost nothing here asserts a literal colour, even though still-open 24 has now settled them. What is
 * asserted is the <i>shape</i>: that the ramp only ever deepens, that it saturates, that a vanilla
 * enchantment's name is never repainted however far past its cap it is pushed, and that the mod keeps its
 * hands off lines it has nothing to say about. Those are the rules, and they outlive any palette — a retune of
 * {@code AeColours} should not have to come with a rewrite of this file.
 */
class EnchantmentTintTest {
    @Nested
    @DisplayName("tints")
    class Tints {
        @Test
        @DisplayName("leaves an ordinary vanilla line alone")
        void ordinaryLineIsUntouched() {
            // The guard that keeps this mod out of every other enchantment line in the game.
            assertFalse(EnchantmentTint.tints(0, false));
        }

        @Test
        @DisplayName("claims a vanilla line once it is past the cap")
        void overCapLineIsClaimed() {
            assertTrue(EnchantmentTint.tints(1, false));
        }

        @Test
        @DisplayName("claims an Aetherial enchantment even at its base level")
        void aetherialIsClaimedAtBaseLevel() {
            assertTrue(EnchantmentTint.tints(0, true));
        }
    }

    @Nested
    @DisplayName("nameColour")
    class NameColour {
        @Test
        @DisplayName("keeps vanilla's gray for a vanilla enchantment, so the mod does not repaint the game")
        void vanillaKeepsItsGray() {
            assertEquals(AeColours.VANILLA_GRAY, EnchantmentTint.nameColour(false));
        }

        @Test
        @DisplayName("marks the reviewed Aetherial category with the aetherial colour")
        void aetherialIsMarked() {
            assertEquals(AeColours.AETHERIAL, EnchantmentTint.nameColour(true));
        }

        @Test
        @DisplayName("Standard mod powers keep gray even though they share the Aetherial namespace")
        void standardModPowersKeepGray() {
            for (String path : java.util.List.of("rocketeer", "windbreaker", "climber", "highstep", "furrow",
                    "landmark", "bubblestream", "pullback", "replanter", "wrangler")) {
                boolean aetherial = EnchantmentProfile.isAetherial("aetherial", path);
                assertEquals(AeColours.VANILLA_GRAY, EnchantmentTint.nameColour(aetherial), path);
                assertFalse(EnchantmentTint.tints(0, aetherial), path);
                assertTrue(EnchantmentTint.tints(1, aetherial), "over-cap numeral still needs tint: " + path);
            }
            for (String path : EnchantmentProfile.aetherialPaths()) {
                assertEquals(AeColours.AETHERIAL,
                    EnchantmentTint.nameColour(EnchantmentProfile.isAetherial("aetherial", path)), path);
            }
        }
    }

    @Nested
    @DisplayName("numeralColour")
    class NumeralColour {
        @Test
        @DisplayName("answers with vanilla's gray for a level that is not past the cap")
        void atOrBelowCapIsVanillaGray() {
            assertEquals(AeColours.VANILLA_GRAY, EnchantmentTint.numeralColour(0));
            assertEquals(AeColours.VANILLA_GRAY, EnchantmentTint.numeralColour(-2));
        }

        @Test
        @DisplayName("starts the ramp at the aetherial colour rather than blending out of vanilla's gray")
        void firstBorrowedLevelIsTheAetherialColour() {
            // The first borrowed level is already this mod's doing; starting at gray would make it look like
            // a level vanilla had granted.
            assertEquals(AeColours.AETHERIAL, EnchantmentTint.numeralColour(1));
        }

        @Test
        @DisplayName("saturates at the danger colour and stays there")
        void saturatesAndHolds() {
            assertEquals(AeColours.DANGER, EnchantmentTint.numeralColour(EnchantmentTint.SATURATION_DEPTH));
            // Unbreaking reaches depth 7 against a vanilla cap of III; everything past saturation reads the
            // same, and the numeral itself carries what is left of the gradation.
            assertEquals(AeColours.DANGER, EnchantmentTint.numeralColour(7));
        }

        @Test
        @DisplayName("moves away from the pale end and toward danger at every step up to saturation")
        void deepensMonotonically() {
            for (int depth = 1; depth < EnchantmentTint.SATURATION_DEPTH; depth++) {
                int here = EnchantmentTint.numeralColour(depth);
                int next = EnchantmentTint.numeralColour(depth + 1);
                assertNotEquals(here, next, "depth " + (depth + 1) + " must not look like depth " + depth);
                assertTrue(distanceToDanger(next) < distanceToDanger(here),
                        "depth " + (depth + 1) + " must sit closer to the danger colour than depth " + depth);
            }
        }

        @Test
        @DisplayName("never renders a curse's warning, because the mixin hands those straight back to vanilla")
        void doesNotOwnTheCurseColour() {
            // Guards the decision rather than the code path: a curse's red is a different warning, so the
            // danger colour must stay distinguishable from it instead of quietly becoming the same value.
            assertNotEquals(0xFF5555, AeColours.DANGER);
        }

        /** How far a colour sits from the danger end, summed over the channels. */
        private static int distanceToDanger(int colour) {
            return Math.abs(((colour >> 16) & 0xFF) - ((AeColours.DANGER >> 16) & 0xFF))
                    + Math.abs(((colour >> 8) & 0xFF) - ((AeColours.DANGER >> 8) & 0xFF))
                    + Math.abs((colour & 0xFF) - (AeColours.DANGER & 0xFF));
        }
    }

    @Nested
    @DisplayName("AeColours.blend")
    class Blend {
        @Test
        @DisplayName("returns the ends exactly, so a saturated ramp is the colour it claims to be")
        void endsAreExact() {
            assertEquals(AeColours.AETHERIAL, AeColours.blend(AeColours.AETHERIAL, AeColours.DANGER, 0.0F));
            assertEquals(AeColours.DANGER, AeColours.blend(AeColours.AETHERIAL, AeColours.DANGER, 1.0F));
        }

        @Test
        @DisplayName("clamps rather than extrapolating past either end")
        void clampsOutOfRange() {
            assertEquals(AeColours.AETHERIAL, AeColours.blend(AeColours.AETHERIAL, AeColours.DANGER, -1.0F));
            assertEquals(AeColours.DANGER, AeColours.blend(AeColours.AETHERIAL, AeColours.DANGER, 4.0F));
        }

        @Test
        @DisplayName("never spills a channel into the one above it")
        void staysWithinTwentyFourBits() {
            // A channel overflowing by one would move the colour into a completely different hue rather than
            // shading it, which is the kind of thing that looks like a renderer bug.
            for (int step = 0; step <= 20; step++) {
                int blended = AeColours.blend(0x000000, 0xFFFFFF, step / 20.0F);
                assertEquals(0, blended & ~0xFFFFFF, "blend must stay inside 24 bits at step " + step);
            }
        }

        @Test
        @DisplayName("widens to opaque ARGB for the GUI calls that draw nothing without an alpha channel")
        void opaqueAddsFullAlpha() {
            assertEquals(0xFFB27BFF, AeColours.opaque(AeColours.AETHERIAL));
        }
    }
}
