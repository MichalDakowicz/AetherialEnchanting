package aetherial.enchant;

/**
 * Whether the seal's Mending can go to a shelf, and which refusal the player is told — one rule for the screen
 * and the server, game-free and unit-tested.
 *
 * <p><b>Two moments, two sets of needs</b> (the user, 2026-09-24):
 *
 * <ul>
 *   <li><b>At the seal</b>, Mending is filed when a shelf has room <i>and a blank book is stocked</i>. A shelf
 *       holds real books, so filing one spends one, as every other way into the library does.
 *   <li><b>Later, the free removal</b> needs <b>an Unbinding Stone as well</b> — it is an extraction in all but
 *       price, so it asks what extraction asks. Free still means no essence and no experience.
 * </ul>
 *
 * <p>Where the seal cannot file, Mending stays on the item, owed and inactive; the free removal is how it comes
 * off afterwards.
 */
public enum MendingFiling {
    FILES,
    NOT_OWED,
    NEEDS_UNBINDING_STONE,
    NEEDS_BLANK_BOOK,
    LIBRARY_FULL;

    public boolean files() {
        return this == FILES;
    }

    /**
     * The seal's own filing. No stone is asked for: the seal is part of an inscription, whose room is pedestals
     * and Braziers.
     */
    public static MendingFiling atSeal(int blankBooks, int libraryRoom) {
        return decide(true, 1, blankBooks, libraryRoom);
    }

    /**
     * The later free removal.
     *
     * <p><b>Precedence is item, then room, then supplies</b>, the order every other verdict in the altar keeps: a
     * Mending that is not owed is told so before anything is said about the room, and a room with no stone is
     * told about the stone before the book it would also need.
     */
    public static MendingFiling removal(boolean owed, int stoneAllowance, int blankBooks, int libraryRoom) {
        return decide(owed, stoneAllowance, blankBooks, libraryRoom);
    }

    private static MendingFiling decide(boolean owed, int stoneAllowance, int blankBooks, int libraryRoom) {
        if (!owed) return NOT_OWED;
        if (stoneAllowance < 1) return NEEDS_UNBINDING_STONE;
        if (libraryRoom < 1) return LIBRARY_FULL;
        if (blankBooks < 1) return NEEDS_BLANK_BOOK;
        return FILES;
    }

    /** The line a refusal is told with, on the Extraction tab and on the action bar alike. */
    public String messageKey() {
        return "gui.aetherial.altar.owed_refused." + this.name().toLowerCase(java.util.Locale.ROOT);
    }
}
