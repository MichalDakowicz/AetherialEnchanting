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

    /** More Braziers than any ceiling here needs, so a case about something else is never decided by depth. */
    private static final int AMPLE_REACH = 99;

    @Nested
    @DisplayName("the altar")
    class Allows {
        @Test
        @DisplayName("raises an enchantment sitting at its vanilla cap in a room with a brazier")
        void allowsAtCap() {
            assertEquals(UpgradeVerdict.ALLOWED,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, CEILING, true, true, AMPLE_REACH));
        }

        @Test
        @DisplayName("raises an already over-cap enchantment while there is room below the ceiling")
        void allowsBelowCeiling() {
            assertEquals(UpgradeVerdict.ALLOWED,
                UpgradeVerdict.of(true, CEILING - 1, VANILLA_MAX, CEILING, true, true, AMPLE_REACH));
        }

        @Test
        @DisplayName("needs no brazier for a level that cannot backlash")
        void allowsWithoutBrazierWhenSafe() {
            // Not a hypothetical: section 14's rule is about creating something dangerous, so an enchantment
            // whose raised level still cannot backlash has nothing for a Brazier to gate.
            assertEquals(UpgradeVerdict.ALLOWED,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, CEILING, false, false, AMPLE_REACH));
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
                UpgradeVerdict.of(false, 0, VANILLA_MAX, CEILING, true, false, 0));
        }

        @Test
        @DisplayName("says the enchantment is absent before saying it is below cap")
        void notPresentWinsOverBelowCap() {
            // Level 0 is also "below the vanilla cap" arithmetically, and telling a player to take an
            // enchantment they do not have to an anvil is nonsense.
            assertEquals(UpgradeVerdict.NOT_PRESENT,
                UpgradeVerdict.of(true, 0, VANILLA_MAX, CEILING, true, false, 0));
        }

        @Test
        @DisplayName("says the enchantment is below cap before mentioning the room")
        void belowCapWinsOverBrazier() {
            assertEquals(UpgradeVerdict.BELOW_VANILLA_CAP,
                UpgradeVerdict.of(true, 1, VANILLA_MAX, CEILING, true, false, 0));
        }

        @Test
        @DisplayName("says there is nowhere left to go before asking for a brazier")
        void ceilingWinsOverBrazier() {
            // The case the class javadoc calls out, and the reason the order is fixed rather than incidental.
            // Both are true; only one of them is honest. "Build a Brazier" implies that building one would
            // raise this, and nothing will raise this.
            assertEquals(UpgradeVerdict.AT_CEILING,
                UpgradeVerdict.of(true, CEILING, VANILLA_MAX, CEILING, true, false, 0));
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
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, VANILLA_MAX, true, true, AMPLE_REACH));
        }

        @Test
        @DisplayName("is never lowered below the vanilla maximum by a bad declaration")
        void ceilingBelowVanillaIsClamped() {
            // A datapack declaring a ceiling under the vanilla cap must not make a legitimate vanilla-legal
            // level unreachable or, worse, readable as over-cap. OverCap.clampCeiling is what prevents it and
            // this is the altar seeing the result.
            assertEquals(UpgradeVerdict.AT_CEILING,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, 2, true, true, AMPLE_REACH));
        }
    }

    @Nested
    @DisplayName("the brazier rule")
    class Brazier {
        @Test
        @DisplayName("refuses to create a level that can backlash in a room without one")
        void refusesDangerousWithoutBrazier() {
            assertEquals(UpgradeVerdict.NEEDS_BRAZIER,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, CEILING, true, false, 0));
        }

        @Test
        @DisplayName("changes only its own two verdicts, over every combination of the item's own facts")
        void theRoomChangesNothingElse() {
            // The invariant the precedence rule rests on, stated as a property rather than as a sentence.
            // This test previously said a Brazier was the *only* thing the room could change and warned that a
            // second room-shaped refusal would break it deliberately, so that "item before room" had to be
            // re-decided rather than quietly assumed. Section 14's depth gate is that second refusal, and the
            // decision is unchanged: the room may only ever turn one of its own two refusals into ALLOWED, and
            // must never touch an answer about the item.
            for (boolean storable : new boolean[] {false, true}) {
                for (int level = 0; level <= CEILING + 1; level++) {
                    for (boolean dangerous : new boolean[] {false, true}) {
                        UpgradeVerdict bareRoom =
                            UpgradeVerdict.of(storable, level, VANILLA_MAX, CEILING, dangerous, false, 0);
                        UpgradeVerdict richRoom = UpgradeVerdict.of(
                            storable, level, VANILLA_MAX, CEILING, dangerous, true, AMPLE_REACH);

                        boolean roomRefused = bareRoom == UpgradeVerdict.NEEDS_BRAZIER
                            || bareRoom == UpgradeVerdict.NEEDS_MORE_BRAZIERS;

                        if (roomRefused) {
                            assertEquals(UpgradeVerdict.ALLOWED, richRoom,
                                "a better room should have unblocked level " + level);
                        } else {
                            assertEquals(bareRoom, richRoom,
                                "the room changed the answer for level " + level + ", which was " + bareRoom);
                        }
                    }
                }
            }
        }
    }

    @Nested
    @DisplayName("the depth gate")
    class DepthGate {
        @Test
        @DisplayName("lets one brazier's reach create the first level past the cap and no more")
        void reachOfOneAllowsExactlyOneLevel() {
            // The rule section 14 is built on, at its first step. A reach of one is what a single clear
            // Brazier earns -- StructureCurve's provisional curve reaches step s at s squared components.
            assertEquals(UpgradeVerdict.ALLOWED,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, CEILING, true, true, 1));
            assertEquals(UpgradeVerdict.NEEDS_MORE_BRAZIERS,
                UpgradeVerdict.of(true, VANILLA_MAX + 1, VANILLA_MAX, CEILING, true, true, 1));
        }

        @Test
        @DisplayName("is measured against the level being created, not the one the item sits at")
        void gatesTheRaisedLevel() {
            // The same choice the Brazier presence rule makes. An item at depth 1 asking for depth 2 is
            // refused by a room that reaches 1, even though the item it is holding is legal in that room.
            assertEquals(UpgradeVerdict.NEEDS_MORE_BRAZIERS,
                UpgradeVerdict.of(true, VANILLA_MAX + 1, VANILLA_MAX, CEILING, true, true, 1));
            assertEquals(UpgradeVerdict.ALLOWED,
                UpgradeVerdict.of(true, VANILLA_MAX + 1, VANILLA_MAX, CEILING, true, true, 2));
        }

        @Test
        @DisplayName("says there is no brazier at all before saying there are too few")
        void presenceWinsOverReach() {
            // Both are true in a bare room, and only one of them is a sentence a player can act on. "Build a
            // Brazier" beats "build more Braziers" when they own none.
            assertEquals(UpgradeVerdict.NEEDS_BRAZIER,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, CEILING, true, false, 0));
        }

        @Test
        @DisplayName("refuses a walled-in brazier's depth while still counting it as present")
        void presenceAndReachDisagree() {
            // The case the two rules exist separately for: a Brazier dimmed to nothing is still somewhere to
            // refill integrity, so the presence rule passes, and it still cannot reach past the cap. The
            // player owns the Brazier they would otherwise be told to go and build.
            assertEquals(UpgradeVerdict.NEEDS_MORE_BRAZIERS,
                UpgradeVerdict.of(true, VANILLA_MAX, VANILLA_MAX, CEILING, true, true, 0));
        }

        @Test
        @DisplayName("does not gate a raise that stays at or below the vanilla cap")
        void doesNotGateBelowCap() {
            // Depth is measured past the cap, so a raise that lands on it has a depth of zero and needs no
            // reach at all. Nothing in the mod produces this today -- BELOW_VANILLA_CAP catches it first --
            // but the arithmetic must not depend on that ordering to be right.
            assertEquals(UpgradeVerdict.BELOW_VANILLA_CAP,
                UpgradeVerdict.of(true, VANILLA_MAX - 1, VANILLA_MAX, CEILING, true, true, 0));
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
