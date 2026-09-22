package aetherial.curse;

/**
 * What the player has decided should happen to a curse the altar pulls off.
 *
 * <p>Section 6 makes this a choice taken <b>before</b> the ritual runs, and the pair is not symmetrical: one of
 * them is the mod's default stance and the other is a thing a player has to reach for.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule.
 */
public enum CurseFate {
    /**
     * The curse comes off into the library, to be buried, sold or put on something the player does not care
     * about.
     *
     * <p><b>The on-spine option.</b> Section 1's one verb is <i>transfer</i>, and section 6 states the rule
     * this follows from: enchantment substance is conserved unless someone decides otherwise and pays for it.
     * A curse is substance like any other.
     */
    MOVED,

    /**
     * The curse is destroyed outright.
     *
     * <p>Available, and deliberately <b>not the default outcome</b> — section 6 calls it a choice the player
     * makes. That distinction is the whole reason this is an enum of two rather than a boolean somewhere: the
     * conservation rule is a rule, and a player stepping outside it should have had to say so.
     */
    DESTROYED;

    /** Whether this fate needs somewhere to put the curse. Only {@link #MOVED} does. */
    public boolean needsLibrarySpace() {
        return this == MOVED;
    }
}
