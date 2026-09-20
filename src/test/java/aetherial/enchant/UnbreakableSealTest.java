package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The Unbreaking-X seal's arithmetic, tested without a game.
 *
 * <p>Unbreaking's vanilla cap is III and the spec declares its ceiling X, so those are the numbers used below —
 * but every case is written against the ceiling as a value rather than against the literal ten, because the
 * ceiling is a datapack number and a pack is entitled to change it.
 */
class UnbreakableSealTest {
    private static final int UNBREAKING_VANILLA_CAP = 3;
    private static final int UNBREAKING_CEILING = 10;

    @Nested
    @DisplayName("sealsAt")
    class SealsAt {
        @Test
        @DisplayName("fires at the top of the declared ladder and nowhere below it")
        void firesOnlyAtTheCeiling() {
            for (int level = 1; level < UNBREAKING_CEILING; level++) {
                assertFalse(UnbreakableSeal.sealsAt(level, UNBREAKING_VANILLA_CAP, UNBREAKING_CEILING),
                        "level " + level + " is not the top of the ladder and must not seal");
            }
            assertTrue(UnbreakableSeal.sealsAt(UNBREAKING_CEILING, UNBREAKING_VANILLA_CAP, UNBREAKING_CEILING));
        }

        @Test
        @DisplayName("follows a datapack that moves the ceiling rather than the spec's own number")
        void followsTheDeclaredCeiling() {
            // A pack declaring VIII means VIII to be the level that delivers on the name.
            assertTrue(UnbreakableSeal.sealsAt(8, UNBREAKING_VANILLA_CAP, 8));
            assertFalse(UnbreakableSeal.sealsAt(8, UNBREAKING_VANILLA_CAP, UNBREAKING_CEILING));
        }

        @Test
        @DisplayName("never fires for an enchantment nobody extended")
        void neverFiresWithoutAnExtension() {
            // Absent-means-unextendable arrives here as a ceiling equal to the vanilla maximum. Sealing on a
            // level vanilla hands out itself would make an ordinary enchanting table produce unbreakable gear.
            assertFalse(UnbreakableSeal.sealsAt(UNBREAKING_VANILLA_CAP, UNBREAKING_VANILLA_CAP,
                    UNBREAKING_VANILLA_CAP));
            // And a ceiling below the vanilla cap clamps up to it, so it is the same case rather than a new one.
            assertFalse(UnbreakableSeal.sealsAt(UNBREAKING_VANILLA_CAP, UNBREAKING_VANILLA_CAP, 1));
        }

        @Test
        @DisplayName("still seals a level somehow above the ceiling, rather than only exactly at it")
        void sealsAboveTheCeilingToo() {
            // Not reachable through the altar, which stops at the ceiling -- but an operator command or another
            // mod can put a level there, and the honest reading of "past the top of the ladder" is sealed.
            assertTrue(UnbreakableSeal.sealsAt(UNBREAKING_CEILING + 5, UNBREAKING_VANILLA_CAP, UNBREAKING_CEILING));
        }
    }

    @Nested
    @DisplayName("restoredDamage")
    class RestoredDamage {
        @Test
        @DisplayName("hands back exactly what was stored, because the wear was held and not forgiven")
        void returnsWhatWasStored() {
            assertEquals(0, UnbreakableSeal.restoredDamage(0, 1561));
            assertEquals(624, UnbreakableSeal.restoredDamage(624, 1561));
        }

        @Test
        @DisplayName("never hands back an item that breaks on the next tick")
        void neverRestoresToDestruction() {
            // Only reachable on a stack somebody edited -- an item damaged to its maximum would have broken
            // before it was ever sealed -- but paying for an extraction and watching the tool shatter in the
            // altar is the wrong outcome for a case nobody can reach by playing.
            assertEquals(1560, UnbreakableSeal.restoredDamage(1561, 1561));
            assertEquals(1560, UnbreakableSeal.restoredDamage(99999, 1561));
        }

        @Test
        @DisplayName("has nothing to restore onto something that is no longer damageable")
        void undamageableGetsNothing() {
            assertEquals(0, UnbreakableSeal.restoredDamage(624, 0));
        }

        @Test
        @DisplayName("refuses to turn a nonsensical stored value into a repair or a negative")
        void clampsNonsenseUpward() {
            assertEquals(0, UnbreakableSeal.restoredDamage(-5, 1561));
        }
    }
}
