package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * What the altar refuses, and — the part worth testing — <b>which refusal it names</b>.
 *
 * <p>The individual conditions are nearly trivial; the precedence between them is not, and it is the thing a
 * player actually experiences. A wrong order here never throws and never writes anything wrong. It sends
 * somebody off to mine for a Brazier that will not help, which is a worse outcome than a crash because nobody
 * reports it as a bug.
 *
 * <p>Every case below therefore sets up a stack that fails <i>several</i> rules at once and asserts the one
 * that comes back — a test that failed one rule at a time would pass under any order at all.
 */
class UpgradeVerdictTest {
    /** Sharpness' shape: vanilla caps at V, this mod's datapack declares VII. */
    private static final int VANILLA_MAX = 5;
    private static final int CEILING = 7;

    @Nested
    @DisplayName("the altar")
    class Allows {
        @Test
        @DisplayName("raises an enchantment sitting at its vanilla cap in a room with a brazier")
        void allowsAtCap() {
            assertEquals(UpgradeVerdict.ALLOWED,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, CEILING, true, true));
        }

        @Test
        @DisplayName("raises an already over-cap enchantment while there is room below the ceiling")
        void allowsBelowCeiling() {
            assertEquals(UpgradeVerdict.ALLOWED,
                UpgradeVerdict.of(true, CEILING - 1, VANILLA_MAX, CEILING, true, true));
        }

        @Test
        @DisplayName("needs no brazier for a level that cannot backlash")
        void allowsWithoutBrazierWhenSafe() {
            // Not a hypothetical: section 14's rule is about creating something dangerous, so an enchantment
            // whose raised level still cannot backlash has nothing for a Brazier to gate.
            assertEquals(UpgradeVerdict.ALLOWED,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, CEILING, false, false));
        }
    }

    @Nested
    @DisplayName("precedence")
    class Precedence {
        @Test
        @DisplayName("says the item cannot hold enchantments before anything else")
        void notEnchantableWinsOverEverything() {
            // A stick in a brazier-less room fails four rules. The one that is true regardless of what was
            // asked about comes first.
            assertEquals(UpgradeVerdict.NOT_ENCHANTABLE,
                UpgradeVerdict.of(false, 0, VANILLA_MAX, CEILING, true, false));
        }

        @Test
        @DisplayName("says the enchantment is absent before saying it is below cap")
        void notPresentWinsOverBelowCap() {
            // Level 0 is also "below the vanilla cap" arithmetically, and telling a player to take an
            // enchantment they do not have to an anvil is nonsense.
            assertEquals(UpgradeVerdict.NOT_PRESENT,
                UpgradeVerdict.of(true, 0, VANILLA_MAX, CEILING, true, false));
        }

        @Test
        @DisplayName("says the enchantment is below cap before mentioning the room")
        void belowCapWinsOverBrazier() {
            assertEquals(UpgradeVerdict.BELOW_VANILLA_CAP,
                UpgradeVerdict.of(true, 1, VANILLA_MAX, CEILING, true, false));
        }

        @Test
        @DisplayName("says there is nowhere left to go before asking for a brazier")
        void ceilingWinsOverBrazier() {
            // The case the class javadoc calls out, and the reason the order is fixed rather than incidental.
            // Both are true; only one of them is honest. "Build a Brazier" implies that building one would
            // raise this, and nothing will raise this.
            assertEquals(UpgradeVerdict.AT_CEILING,
                UpgradeVerdict.of(true, CEILING, VANILLA_MAX, CEILING, true, false));
        }
    }

    @Nested
    @DisplayName("the ceiling")
    class Ceiling {
        @Test
        @DisplayName("stops an enchantment with none declared at its vanilla maximum")
        void undeclaredCeilingIsTheVanillaMax() {
            // An absent ceiling entry means "not extendable", and it arrives here as ceiling == vanillaMax
            // rather than as a flag. Worth a test because it means the no-entry case needs no branch at all --
            // and a future refactor that "simplified" this into one would have to keep that true.
            assertEquals(UpgradeVerdict.AT_CEILING,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, VANILLA_MAX, true, true));
        }

        @Test
        @DisplayName("is never lowered below the vanilla maximum by a bad declaration")
        void ceilingBelowVanillaIsClamped() {
            // A datapack declaring a ceiling under the vanilla cap must not make a legitimate vanilla-legal
            // level unreachable or, worse, readable as over-cap. OverCap.clampCeiling is what prevents it and
            // this is the altar seeing the result.
            assertEquals(UpgradeVerdict.AT_CEILING,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, 2, true, true));
        }
    }

    @Nested
    @DisplayName("the brazier rule")
    class Brazier {
        @Test
        @DisplayName("refuses to create a level that can backlash in a room without one")
        void refusesDangerousWithoutBrazier() {
            assertEquals(UpgradeVerdict.NEEDS_BRAZIER,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, CEILING, true, false));
        }

        @Test
        @DisplayName("is the only verdict the room can change, over every combination of the item's own facts")
        void theRoomChangesNothingElse() {
            // The invariant the precedence rule rests on, stated as a property rather than as a sentence: a
            // Brazier may turn NEEDS_BRAZIER into something else and must never touch any other answer. If a
            // second room-shaped refusal is ever added this fails, which is the point -- "item before room"
            // would then have to be re-decided rather than quietly assumed to still hold.
            for (boolean storable : new boolean[] {false, true}) {
                for (int level = 0; level <= CEILING + 1; level++) {
                    for (boolean dangerous : new boolean[] {false, true}) {
                        UpgradeVerdict without =
                            UpgradeVerdict.of(storable, level, VANILLA_MAX, CEILING, dangerous, false);
                        UpgradeVerdict with =
                            UpgradeVerdict.of(storable, level, VANILLA_MAX, CEILING, dangerous, true);

                        if (without == UpgradeVerdict.NEEDS_BRAZIER) {
                            assertEquals(UpgradeVerdict.ALLOWED, with,
                                "a brazier should have unblocked level " + level);
                        } else {
                            assertEquals(without, with,
                                "the room changed the answer for level " + level + ", which was " + without);
                        }
                    }
                }
            }
        }
    }

    @Nested
    @DisplayName("isAllowed")
    class Allowed {
        @Test
        @DisplayName("is true for exactly one constant")
        void onlyAllowedIsAllowed() {
            assertTrue(UpgradeVerdict.ALLOWED.isAllowed());
            for (UpgradeVerdict verdict : UpgradeVerdict.values()) {
                if (verdict != UpgradeVerdict.ALLOWED) {
                    assertFalse(verdict.isAllowed(), verdict + " reported itself allowed");
                }
            }
        }
    }
}
