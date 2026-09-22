package aetherial.curse;

/**
 * What the player has decided should happen to a curse the altar pulls off.
 *
 * <p>Section 6 makes this a choice taken <b>before</b> the ritual runs, and the three are not equals: two of
 * them conserve the curse and one destroys it, which is the line the mod's own rule is drawn along.
 *
 * <h2>Why "moved" is two constants rather than one</h2>
 *
 * <p>Section 6 says <i>moved</i> and describes the player <i>holding a cursed book to bury, sell to the
 * magician, or put on something they do not care about</i>. Section 4 says a book is the <b>transport format,
 * not the storage format</b>, minted on demand when the player wants to carry an enchantment out. Read together
 * those are two different destinations for the same verb, and the question of which one the purge produces was
 * put to the user. <b>The answer was that the player chooses, in the GUI</b> — so both exist and the altar picks
 * neither.
 *
 * <p>That is the right answer rather than a compromise, and the reason is that the two destinations are wanted
 * at different moments. A curse pulled off gear you are about to wear wants filing and forgetting; a curse you
 * intend to sell or bury has to be something you can carry. An altar that picked one would be making a
 * logistics decision on the player's behalf every single time.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule.
 */
public enum CurseFate {
    /**
     * The curse is filed into the room's library, like any other extraction.
     *
     * <p>The tidy option, and the one that costs the player no inventory slot. It needs shelf space, which is
     * the only way the three fates differ in what the altar will refuse.
     */
    TO_LIBRARY,

    /**
     * The curse is minted onto an enchanted book and handed to the player.
     *
     * <p>Section 6's own sentence — <i>the player is then holding a cursed book to bury, sell to the magician,
     * or put on something they do not care about</i> — and section 4's transport format, which turns out to need
     * <b>no item of this mod's own</b>: vanilla's enchanted book carries any enchantment in
     * {@code STORED_ENCHANTMENTS}, curses included, and {@code EnchantmentHelper.createBook} mints one. An
     * earlier note in this repo claimed this fate was blocked on an unbuilt book item; that was simply wrong,
     * and section 10's aetherial <i>tomes</i> — which are a reagent — are what it had confused it with.
     *
     * <p>Needs no shelf space, and so is the fate that still works in a room with no library at all.
     */
    TO_BOOK,

    /**
     * The curse is destroyed outright.
     *
     * <p>Available, and deliberately <b>not</b> what the altar does if the player says nothing — section 6
     * calls it a choice the player makes. The mod's rule is that enchantment substance is conserved unless
     * someone decides otherwise and pays for it, and stepping outside a rule should have had to be said.
     */
    DESTROYED;

    /**
     * Whether this fate needs a shelf to put the curse on.
     *
     * <p>Only {@link #TO_LIBRARY}. The other two are the reason {@code CurseVerdict.LIBRARY_FULL} is
     * conditional rather than a flat gate: telling a player to clear a shelf they were never going to use is
     * the same mistake as naming a Brazier that would not have helped.
     */
    public boolean needsLibrarySpace() {
        return this == TO_LIBRARY;
    }

    /** Whether the curse survives the ritual in some form. True for both of the conserving fates. */
    public boolean conserves() {
        return this != DESTROYED;
    }
}
