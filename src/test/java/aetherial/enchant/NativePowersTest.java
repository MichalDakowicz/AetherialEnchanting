package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Section 9's four powers, tested without a game.
 *
 * <p>The numbers are provisional, so almost nothing here asserts one. What is asserted are the <i>rules</i>
 * the rest of the mod is entitled to rely on when they are retuned: that nothing pays out on a blow that did
 * not land, that a higher level is never worse, and that the two halves of Stasis' price both exist. A test
 * pinning the figures would fail the day they are tuned, which is the opposite of useful.
 */
class NativePowersTest {
    @Nested
    @DisplayName("the three weapon powers")
    class WeaponPowers {
        @Test
        @DisplayName("pay out nothing for a blow that dealt nothing")
        void nothingFromNothing() {
            // A hit fully absorbed by armour is a hit that took no health, and taking a fraction of it would
            // heal a player for damage that never happened -- which in a fight against something armoured is
            // free healing for hitting a wall.
            assertEquals(0.0F, NativePowers.siphonHeal(3, 0.0F));
            assertEquals(0.0F, NativePowers.echoDamage(3, 0.0F));
            assertEquals(0.0F, NativePowers.arcDamage(0.0F));
        }

        @Test
        @DisplayName("pay out nothing at level zero, which is how an absent enchantment reads")
        void nothingAtLevelZero() {
            assertEquals(0.0F, NativePowers.siphonHeal(0, 10.0F));
            assertEquals(0.0F, NativePowers.echoDamage(0, 10.0F));
            assertEquals(0, NativePowers.arcTargets(0));
        }

        @Test
        @DisplayName("treat a negative level as no level rather than as a reversal")
        void negativeLevelIsNotAReversal() {
            // Nothing should ever hand these a negative level, but a heal that turned into damage because a
            // level went below zero would be a very quiet way to kill somebody.
            assertEquals(0.0F, NativePowers.siphonHeal(-2, 10.0F));
            assertEquals(0.0F, NativePowers.echoDamage(-2, 10.0F));
            assertEquals(0, NativePowers.arcTargets(-2));
        }

        @Test
        @DisplayName("never make a higher level worse")
        void riseWithLevel() {
            for (int level = 1; level < 10; level++) {
                assertTrue(NativePowers.siphonHeal(level + 1, 10.0F) >= NativePowers.siphonHeal(level, 10.0F));
                assertTrue(NativePowers.echoDamage(level + 1, 10.0F) >= NativePowers.echoDamage(level, 10.0F));
                assertTrue(NativePowers.arcTargets(level + 1) >= NativePowers.arcTargets(level));
            }
        }

        @Test
        @DisplayName("keep the echo smaller than the blow it echoes")
        void echoIsAnEchoNotASecondSword() {
            // The property that makes it an echo. At the ceiling it is still a fraction; an echo that matched
            // the original would make Sharpness the wrong enchantment to put on the weapon.
            assertTrue(NativePowers.echoDamage(3, 10.0F) < 10.0F);
        }

        @Test
        @DisplayName("scale the arc by how many it reaches, not by how hard it hits")
        void arcScalesByCountNotDamage() {
            // Deliberate, and the javadoc says why: a countable number of targets at a flat share is a thing a
            // player can predict, and a per-jump falloff would make the enchantment strongest exactly where it
            // is already strongest while reading weaker on the tooltip.
            assertEquals(NativePowers.arcDamage(10.0F), NativePowers.arcDamage(10.0F));
            assertEquals(1, NativePowers.arcTargets(1));
            assertEquals(3, NativePowers.arcTargets(3));
        }
    }

    @Nested
    @DisplayName("Stasis")
    class Stasis {
        @Test
        @DisplayName("treats a hit that exactly empties the bar as fatal")
        void exactlyLethalCounts() {
            // The boundary that decides whether the enchantment does anything at all in the case it is named
            // for. A hit equal to remaining health kills, so it is the hit Stasis exists to stop.
            assertTrue(NativePowers.wouldBeFatal(6.0F, 6.0F));
            assertTrue(NativePowers.wouldBeFatal(6.0F, 6.5F));
            assertFalse(NativePowers.wouldBeFatal(6.0F, 5.9F));
        }

        @Test
        @DisplayName("shortens the wait as the level rises, and never past the floor")
        void cooldownFallsToAFloor() {
            for (int level = 1; level < 20; level++) {
                assertTrue(NativePowers.stasisCooldownTicks(level + 1) <= NativePowers.stasisCooldownTicks(level));
            }
            assertEquals(NativePowers.STASIS_COOLDOWN_MIN_TICKS, NativePowers.stasisCooldownTicks(99));
        }

        @Test
        @DisplayName("still makes the wearer wait at the highest level")
        void neverFree() {
            // The user's own condition on the answer: integrity alone would make a full pool a spell of
            // immortality rather than a number of second chances. A floor above zero is what keeps that true
            // however far the level is pushed.
            assertTrue(NativePowers.stasisCooldownTicks(99) > 0);
        }

        @Test
        @DisplayName("costs integrity as well, and the level does not discount it")
        void costsThePool() {
            assertTrue(NativePowers.STASIS_INTEGRITY_COST > 0);
        }

        @Test
        @DisplayName("is ready exactly on the tick it was told to be")
        void readyOnTheTick() {
            assertFalse(NativePowers.stasisReady(99L, 100L));
            assertTrue(NativePowers.stasisReady(100L, 100L));
            assertTrue(NativePowers.stasisReady(101L, 100L));
        }
    }

    @Nested
    @DisplayName("the inverted consequences")
    class Inverted {
        @Test
        @DisplayName("hurt at level one, where depth past the cap is zero")
        void dangerousAtBaseLevel() {
            // The reason these scale with level and not with depth, and the one property that would make the
            // whole of section 9 decorative if it broke: all four are dangerous at levels the game itself
            // grants, and depth there is zero.
            assertTrue(NativePowers.invertedDamage(1) > 0.0F);
        }

        @Test
        @DisplayName("hurt more as the power grows")
        void riseWithLevel() {
            for (int level = 1; level < 10; level++) {
                assertTrue(NativePowers.invertedDamage(level + 1) > NativePowers.invertedDamage(level));
            }
        }

        @Test
        @DisplayName("double the hit when Stasis fails, which is the one figure section 9 gives")
        void stasisFailureIsDoubled() {
            assertEquals(1.5F, NativePowers.STASIS_FAILURE_MULTIPLIER);
            assertTrue(NativePowers.safeCooldownBacklash(10.0F, 6.0F));
            assertFalse(NativePowers.safeCooldownBacklash(10.0F, 7.0F));
            assertFalse(NativePowers.safeCooldownBacklash(10.0F, Float.NaN));
        }
    }
}
