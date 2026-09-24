package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/** The enchanting page's rules. The weights are provisional, so what is pinned is their shape. */
class EnchantingTabTest {
    @Test
    @DisplayName("the top offer costs 3 levels at level 30 and 5 below it — the line the idea began as")
    void theDumpedSentence() {
        assertEquals(3, EnchantingTab.levelPrice(2, 30, 30));
        assertEquals(3, EnchantingTab.levelPrice(2, 30, 41));
        assertEquals(5, EnchantingTab.levelPrice(2, 30, 29));
        assertEquals(5, EnchantingTab.levelPrice(2, 30, 5));
    }

    @Test
    @DisplayName("every offer follows the same rule: vanilla's price if its requirement is met, two more if not")
    void everySlot() {
        assertEquals(1, EnchantingTab.levelPrice(0, 8, 8));
        assertEquals(3, EnchantingTab.levelPrice(0, 8, 7));
        assertEquals(2, EnchantingTab.levelPrice(1, 19, 19));
        assertEquals(4, EnchantingTab.levelPrice(1, 19, 0));
        for (int slot = 0; slot < EnchantingTab.OFFERS; slot++) {
            assertEquals(slot + 1, EnchantingTab.lapisPrice(slot));
        }
    }

    @Test
    @DisplayName("the fourth offer costs four levels and four lapis, and the same premium below its requirement")
    void fourthOffer() {
        assertEquals(4, EnchantingTab.levelPrice(EnchantingTab.FOURTH, 40, 40));
        assertEquals(6, EnchantingTab.levelPrice(EnchantingTab.FOURTH, 40, 39));
        assertEquals(4, EnchantingTab.lapisPrice(EnchantingTab.FOURTH));
        assertTrue(EnchantingTab.FOURTH_ESSENCE > 0);
    }

    @Test
    @DisplayName("refuses a fifth offer")
    void fourOffers() {
        assertThrows(IllegalArgumentException.class, () -> EnchantingTab.levelPrice(4, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> EnchantingTab.lapisPrice(-1));
    }

    @Test
    @DisplayName("the fourth offer is rolled past fifteen bookshelves: a full room's requirement is forty")
    void fourthRequirement() {
        assertEquals(20, EnchantingTab.fourthBookcases(15));
        assertEquals(20, EnchantingTab.fourthBookcases(40));
        for (int first = 0; first < 8; first++) {
            for (int second = 0; second <= 20; second++) {
                assertEquals(40, EnchantingTab.fourthRequirement(first, second, 15));
            }
        }
        // And it always asks more than the third offer could at the same power, which is what makes it stronger.
        for (int power = 0; power <= EnchantingTab.MAX_POWER; power++) {
            assertTrue(EnchantingTab.fourthRequirement(0, 0, power) > power * 2);
        }
    }

    @Test
    @DisplayName("raises one enchantment past the cap sometimes, never when nothing is eligible")
    void overCapPick() {
        assertEquals(-1, EnchantingTab.overCapPick(0.0, 0.0, 0));
        assertEquals(-1, EnchantingTab.overCapPick(EnchantingTab.OVER_CAP_CHANCE, 0.0, 3));
        assertEquals(0, EnchantingTab.overCapPick(0.0, 0.0, 3));
        assertEquals(2, EnchantingTab.overCapPick(0.0, 0.9999, 3));
        assertEquals(2, EnchantingTab.overCapPick(0.0, 1.0, 3));
    }

    @Test
    @DisplayName("a bare room is a table with no bookshelves, and power caps at vanilla's fifteen")
    void powerBounds() {
        assertEquals(0, EnchantingTab.power(RoomSurvey.empty()));
        RoomSurvey.Builder packed = RoomSurvey.builder();
        for (int i = 0; i < 40; i++) {
            packed.add(ComponentRole.AMBIENCE, 1.0);
        }
        assertEquals(EnchantingTab.MAX_POWER, EnchantingTab.power(packed.build()));
    }

    @Test
    @DisplayName("a vanilla bookshelf, as ambience, is worth one; each of the mod's blocks is worth more")
    void weights() {
        assertEquals(1.0, EnchantingTab.weight(ComponentRole.AMBIENCE));
        for (ComponentRole role : ComponentRole.values()) {
            if (role != ComponentRole.AMBIENCE) {
                assertTrue(EnchantingTab.weight(role) > EnchantingTab.weight(ComponentRole.AMBIENCE), role.name());
            }
        }
    }

    @Test
    @DisplayName("walls dim a Brazier's share, and never a shelf's")
    void obstruction() {
        RoomSurvey clear = RoomSurvey.builder().add(ComponentRole.BRAZIER, 1.0).build();
        RoomSurvey walled = RoomSurvey.builder().add(ComponentRole.BRAZIER, 0.5).build();
        assertTrue(EnchantingTab.power(walled) < EnchantingTab.power(clear));

        RoomSurvey shelfClear = RoomSurvey.builder().add(ComponentRole.SHELF, 1.0).build();
        RoomSurvey shelfWalled = RoomSurvey.builder().add(ComponentRole.SHELF, 0.1).build();
        assertEquals(EnchantingTab.power(shelfClear), EnchantingTab.power(shelfWalled));
    }
}
