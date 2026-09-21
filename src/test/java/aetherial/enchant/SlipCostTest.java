package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A slip's chip, without a game.
 *
 * <p>Here rather than in a gametest because the in-world half cannot run headlessly: applying the hidden
 * fatigue sends a packet, so it needs a player with a live connection, and neither mock the gametest framework
 * offers has a usable one. The arithmetic is the part that can be wrong anyway.
 */
class SlipCostTest {
    private static final int CHIP = BacklashEffects.SLIP_TOOL_DAMAGE;

    @Test
    @DisplayName("never destroys the tool, at any durability or wear")
    void neverDestroys() {
        // Swept rather than spot-checked: the chip is a provisional number, and a future tuning pass that
        // raised it would pass any single-value test while destroying tools at the bottom of their bar.
        for (int max = 1; max <= 2032; max++) {
            for (int damage = 0; damage < max; damage++) {
                int chipped = SlipCost.chippedDamage(damage, max, CHIP);
                assertTrue(chipped < max,
                    "a tool at " + damage + "/" + max + " was destroyed by a slip");
            }
        }
    }

    @Test
    @DisplayName("never repairs the tool")
    void neverRepairs() {
        // The clamp's other direction, and the one easy to lose: a tool already at or past the limit must stay
        // where it is rather than being healed by a punishment.
        for (int max = 1; max <= 512; max++) {
            for (int damage = 0; damage < max; damage++) {
                assertTrue(SlipCost.chippedDamage(damage, max, CHIP) >= damage,
                    "a slip repaired a tool at " + damage + "/" + max);
            }
        }
    }

    @Test
    @DisplayName("takes the whole chip when there is room for it")
    void takesTheChip() {
        assertEquals(10 + CHIP, SlipCost.chippedDamage(10, 1561, CHIP));
    }

    @Test
    @DisplayName("takes nothing from an item with no durability bar")
    void ignoresIndestructibles() {
        // A tool this mod sealed unbreakable at Unbreaking X reports no maximum, and a slip must leave it be
        // rather than inventing wear for something that cannot wear.
        assertEquals(0, SlipCost.chippedDamage(0, 0, CHIP));
        assertEquals(7, SlipCost.chippedDamage(7, -1, CHIP));
    }

    @Test
    @DisplayName("stops exactly one point short, on a tool already there")
    void stopsAtTheClamp() {
        assertEquals(1560, SlipCost.chippedDamage(1560, 1561, CHIP));
        assertEquals(1560, SlipCost.chippedDamage(1559, 1561, CHIP));
    }
}
