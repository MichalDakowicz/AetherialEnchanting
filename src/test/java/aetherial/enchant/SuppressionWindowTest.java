package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The window that carries a backlash's decision from the damage event to the effect it suppresses.
 *
 * <p>Every case here is one that would be silent in play. A suppression that leaks onto the next hit looks
 * like thorns that sometimes does not fire; one that is lost half way through looks like thorns that
 * sometimes does. Neither leaves a message in a log, and both need a player wearing two enchanted pieces and
 * an unlucky tick to reproduce — which is why the class exists separately from the game at all.
 */
class SuppressionWindowTest {
    /** The victim ids are arbitrary; these two names just make the intent of each case readable. */
    private static final int DEFENDER = 7;
    private static final int ATTACKER = 9;

    @Nested
    @DisplayName("within one hit")
    class WithinOneHit {
        @Test
        @DisplayName("suppresses what it was armed with, and nothing else")
        void suppressesOnlyWhatWasArmed() {
            SuppressionWindow<String> window = new SuppressionWindow<>();
            window.arm(DEFENDER, 100L, List.of("boots"));

            assertTrue(window.suppresses(DEFENDER, 100L, "boots"::equals));
            assertFalse(window.suppresses(DEFENDER, 100L, "helmet"::equals));
        }

        @Test
        @DisplayName("suppresses every armed token, not just the first one read")
        void doesNotConsumeOnRead() {
            // A player can wear the same enchantment on four pieces, and vanilla asks about each of them in
            // turn. A read that cleared the entry would suppress the first piece and let the other three
            // retaliate -- which reads in play as the backlash working one time in four.
            SuppressionWindow<String> window = new SuppressionWindow<>();
            window.arm(DEFENDER, 100L, List.of("boots", "helmet"));

            assertTrue(window.suppresses(DEFENDER, 100L, "boots"::equals));
            assertTrue(window.suppresses(DEFENDER, 100L, "helmet"::equals));
            assertTrue(window.suppresses(DEFENDER, 100L, "boots"::equals));
        }

        @Test
        @DisplayName("says nothing about a victim it was never armed for")
        void unknownVictim() {
            SuppressionWindow<String> window = new SuppressionWindow<>();
            window.arm(DEFENDER, 100L, List.of("boots"));

            assertFalse(window.suppresses(ATTACKER, 100L, "boots"::equals));
        }
    }

    @Nested
    @DisplayName("between hits")
    class BetweenHits {
        @Test
        @DisplayName("stops being true on the next tick")
        void expiresWithTheTick() {
            SuppressionWindow<String> window = new SuppressionWindow<>();
            window.arm(DEFENDER, 100L, List.of("boots"));

            // The path that leaves a decision behind: the hit was cancelled after the roll, or nothing ever
            // reached the effect that would have consumed it. Without the tick check that leftover lands on
            // whichever hit comes next, which could be minutes later.
            assertFalse(window.suppresses(DEFENDER, 101L, "boots"::equals));
        }

        @Test
        @DisplayName("a second hit in the same tick replaces the first one's decision")
        void rearmingClears() {
            SuppressionWindow<String> window = new SuppressionWindow<>();
            window.arm(DEFENDER, 100L, List.of("boots"));

            // Two mobs hitting the same player on the same tick is ordinary. The tick check cannot separate
            // them -- it is the same tick -- so the caller arms on every hit and an empty list is what makes
            // the previous decision stop being true. This is the case that rule exists for.
            window.arm(DEFENDER, 100L, List.of());
            assertFalse(window.suppresses(DEFENDER, 100L, "boots"::equals));
        }
    }

    @Nested
    @DisplayName("when a suppressed effect starts a hit of its own")
    class NestedHits {
        @Test
        @DisplayName("keeps one victim's decision when another victim is armed inside it")
        void nestedHitLeavesTheOuterDecisionAlone() {
            // The case a single remembered decision gets wrong. The defender's first piece retaliates, that
            // damages the attacker, and hurting the attacker runs the same listener again -- from inside the
            // loop still walking the defender's armour. One slot would have been overwritten here and the
            // defender's second piece would retaliate when it should not.
            SuppressionWindow<String> window = new SuppressionWindow<>();
            window.arm(DEFENDER, 100L, List.of("boots", "helmet"));

            window.arm(ATTACKER, 100L, List.of());

            assertTrue(window.suppresses(DEFENDER, 100L, "helmet"::equals));
        }
    }

    @Nested
    @DisplayName("what it holds on to")
    class Housekeeping {
        @Test
        @DisplayName("forgets everything from an earlier tick when it is next armed")
        void pruningOnArm() {
            // Nothing else prunes, so without this a player who backlashed once and then logged out would be
            // remembered for the life of the server. Small, but it holds item stacks.
            SuppressionWindow<String> window = new SuppressionWindow<>();
            window.arm(DEFENDER, 100L, List.of("boots"));
            assertEquals(1, window.armedVictims());

            window.arm(ATTACKER, 101L, List.of("sword"));
            assertEquals(1, window.armedVictims());
        }

        @Test
        @DisplayName("forgets a stale decision when it is read rather than leaving it")
        void pruningOnRead() {
            SuppressionWindow<String> window = new SuppressionWindow<>();
            window.arm(DEFENDER, 100L, List.of("boots"));

            window.suppresses(DEFENDER, 101L, "boots"::equals);
            assertEquals(0, window.armedVictims());
        }

        @Test
        @DisplayName("holds two victims armed on the same tick")
        void twoVictimsOneTick() {
            SuppressionWindow<String> window = new SuppressionWindow<>();
            window.arm(DEFENDER, 100L, List.of("boots"));
            window.arm(ATTACKER, 100L, List.of("sword"));

            assertEquals(2, window.armedVictims());
            assertTrue(window.suppresses(DEFENDER, 100L, "boots"::equals));
            assertTrue(window.suppresses(ATTACKER, 100L, "sword"::equals));
        }
    }
}
