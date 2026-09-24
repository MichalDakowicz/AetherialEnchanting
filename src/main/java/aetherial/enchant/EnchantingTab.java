package aetherial.enchant;

import java.util.EnumMap;
import java.util.Map;

import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * The altar's enchanting page: vanilla's enchanting table, with the room as its bookshelves and the rough edges
 * taken off. The arithmetic is here and game-free; {@code AeEnchantingTable} does the rest with vanilla's own
 * offer functions.
 *
 * <p>Every rule here is the user's (2026-09-24), from one dumped line — <i>max power enchanting costs 5 levels but
 * doesn't need 30, but if the player has 30 it costs 3</i> — and the questions it opened:
 *
 * <ul>
 *   <li><b>No level requirement, a premium instead.</b> Each offer costs vanilla's own levels (1, 2, 3) to a player
 *       who meets that offer's vanilla requirement, and {@value #PREMIUM} more to one who does not. So the top
 *       offer is 3 levels at level 30 and 5 below it, which is the sentence the idea began as.
 *   <li><b>A reroll costs {@value #REROLL_LAPIS} lapis.</b> It draws a new set of offers — vanilla's enchantment
 *       seed, moved on the same way enchanting moves it.
 *   <li><b>Every enchantment an offer will give is shown</b>, rather than vanilla's one clue.
 *   <li><b>The offers' strength is the room's</b>: every component counts, with its own weight per role, and the
 *       mod's blocks count for more than a vanilla one. <b>Vanilla bookshelves count too</b>, as ambience — the
 *       same role that makes rituals better, so a library of bookshelves is worth building for both.
 * </ul>
 *
 * <p><b>The weights are provisional.</b> They were picked so a vanilla bookshelf is worth exactly what it is worth
 * at an enchanting table — one — and so the mod's own blocks, each of which unlocks an operation, are worth two or
 * three. Fifteen is vanilla's cap and this keeps it: a player who has built the room can reach the top of the
 * table without a wall of shelves.
 */
public final class EnchantingTab {
    /** Vanilla's three offers. */
    public static final int OFFERS = 3;

    /** What skipping an offer's level requirement adds to its price, in levels. */
    public static final int PREMIUM = 2;

    /** What a reroll costs. */
    public static final int REROLL_LAPIS = 3;

    /** Vanilla's bookshelf cap: past fifteen, {@code EnchantmentHelper.getEnchantmentCost} stops listening. */
    public static final int MAX_POWER = 15;

    private static final Map<ComponentRole, Double> WEIGHTS = new EnumMap<>(Map.of(
        ComponentRole.UNBINDING_STONE, 2.0,
        ComponentRole.PEDESTAL, 2.0,
        ComponentRole.SHELF, 2.0,
        ComponentRole.BRAZIER, 3.0,
        ComponentRole.WARDING_OBELISK, 3.0,
        // A vanilla bookshelf is ambience, and is worth what it is worth at a table. So is a candle, which the
        // ambience tag already held -- the room's decoration is the altar's bookcase.
        ComponentRole.AMBIENCE, 1.0));

    private EnchantingTab() {}

    /** How much one component of this role adds, before obstruction. */
    public static double weight(ComponentRole role) {
        return WEIGHTS.getOrDefault(role, 0.0);
    }

    /**
     * The room's enchanting power, in vanilla's bookshelf units, 0 to {@value #MAX_POWER}.
     *
     * <p><b>Linear in components, not on the diminishing curve.</b> The curve is there so power past the cap stays
     * expensive; this is a vanilla table's bookcase count, which vanilla counts linearly and caps. Obstruction
     * dims what it dims everywhere else — a walled-in Brazier is worth less here too — and a shelf, which is
     * storage and never dimmed, is counted whole.
     */
    public static int power(RoomSurvey room) {
        double total = 0.0;
        for (ComponentRole role : ComponentRole.values()) {
            double each = weight(role);
            if (each <= 0.0) {
                continue;
            }
            double components = role.contribution() == ComponentRole.Contribution.CAPACITY
                ? room.count(role) : room.effectiveCount(role);
            total += each * components;
        }
        return (int) Math.min(MAX_POWER, Math.floor(total + 1e-9));
    }

    /**
     * What an offer costs in levels.
     *
     * @param slot        0, 1 or 2 — the offer's position, which is vanilla's price in levels less one.
     * @param requirement the level vanilla would demand before it let the player take this offer at all.
     * @param playerLevel the player's level now.
     */
    public static int levelPrice(int slot, int requirement, int playerLevel) {
        requireSlot(slot);
        int base = slot + 1;
        return playerLevel >= requirement ? base : base + PREMIUM;
    }

    /** What an offer costs in lapis: vanilla's own, one per position. */
    public static int lapisPrice(int slot) {
        requireSlot(slot);
        return slot + 1;
    }

    private static void requireSlot(int slot) {
        if (slot < 0 || slot >= OFFERS) {
            throw new IllegalArgumentException("an enchanting offer is slot 0, 1 or 2");
        }
    }
}
