package aetherial.library;

/**
 * One kind of thing a library can hold: an enchantment at a level.
 *
 * <p><b>The enchantment is a string id rather than a {@code Holder<Enchantment>}</b>, and that is the workspace
 * rule rather than a shortcut — the library's arithmetic has to unit-test without a game on the classpath, and
 * a registry holder is the most game-bound object there is. The conversion happens at the edge, in the class
 * that reads and writes the altar's stored library. The same split is why {@code RoomSurvey} keys on an enum of
 * this mod's own rather than on a block.
 *
 * <p><b>Level is part of the identity, not a quantity.</b> Sharpness IV and Sharpness V are two different
 * things to store, look for and take out, exactly as two different books are. Nothing here merges them: the mod
 * runs on <i>transfer</i> (section 1) and extraction is lossless (section 5), so an enchantment that went into
 * the library comes out as what went in. An anvil-style "two IVs make a V" would be a second system with its
 * own rules, and it is not in the spec.
 *
 * <p>Ordered by id first and then by <b>level descending</b>, so that the highest level of an enchantment is
 * the first one a player sees under its name. Ascending would bury the one they built the room for.
 */
public record LibraryEntry(String enchantmentId, int level) implements Comparable<LibraryEntry> {
    /**
     * Rejects rather than clamps, which is the opposite of what {@code Integrity} and {@code Essence} do — and
     * the difference is where the values come from. Those two are read off items and saves that a command or an
     * older rule may have written, so they have to cope. An entry is <i>constructed</i> by this mod at the
     * moment something is stored, so a blank id or a level of zero is a bug in the caller, and a library that
     * quietly accepted one would hand back a book that cannot exist.
     */
    public LibraryEntry {
        if (enchantmentId == null || enchantmentId.isBlank()) {
            throw new IllegalArgumentException("a library entry needs an enchantment id");
        }
        if (level < 1) {
            throw new IllegalArgumentException("a library entry needs a level of at least 1, got " + level);
        }
    }

    /**
     * Whether this entry answers a player's typed query.
     *
     * <p>Matched against the id, in both its full and its path-only form, so that "sharpness" finds
     * {@code minecraft:sharpness} and "minecraft:" finds everything vanilla. <b>Not against the display
     * name</b>, which is a translated string and therefore lives on the other side of the game-free line; a
     * surface that wants to search what the player actually reads has the translations and should filter on
     * those as well. This is the half that can be tested without a game, not the whole of search.
     */
    public boolean matches(String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String needle = query.toLowerCase(java.util.Locale.ROOT).trim();
        String id = this.enchantmentId.toLowerCase(java.util.Locale.ROOT);
        return id.contains(needle) || this.path(id).contains(needle);
    }

    /** The part after the namespace separator, or the whole id when there is none. */
    private String path(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? id : id.substring(colon + 1);
    }

    @Override
    public int compareTo(LibraryEntry other) {
        int byId = this.enchantmentId.compareTo(other.enchantmentId);
        return byId != 0 ? byId : Integer.compare(other.level, this.level);
    }
}
