package aetherial.extract;

/**
 * Whether the altar will pull the chosen enchantments off an item and into the library, and — when it will not
 * — <b>which</b> reason the player is told.
 *
 * <p>Shaped after {@link aetherial.enchant.UpgradeVerdict} and for its reasons: a GUI cannot show a
 * {@code false}, and the situations behind one are the difference between "put something in the slot", "build
 * an Unbinding Stone", "untick one of those" and "go and earn some essence".
 *
 * <h2>Precedence is the point, not the list</h2>
 *
 * <p>Several of these are true at once most of the time, and the surface shows <b>one</b> sentence. The rule
 * {@code UpgradeVerdict} set is inherited and extended by one step: <b>say what is true of the item, then what
 * is true of the room, then what is true of the player's pockets.</b> Each of those three sounds more like a
 * promise than the one before it, and a refusal that sounds like a promise is the one that wastes a player's
 * evening.
 *
 * <p>Two orderings inside that are decisions rather than consequences of it:
 *
 * <ul>
 *   <li><b>{@link #CURSED} before {@link #OVER_CAP_NEEDS_RITUAL}.</b> Both are "not through this door", but a
 *       curse has a different door — section 6's forced removal, which is a paid operation that can fail — and
 *       an over-cap level has yet another. Naming the curse first matters because a curse is the one a player
 *       is most likely to have ticked by accident, having selected everything on a found item.
 *   <li><b>{@link #LIBRARY_FULL} before {@link #TOO_MANY_CHOSEN}.</b> Unticking is the fix for the second and
 *       cannot possibly be the fix for the first, so offering it when the library has no room at all is the
 *       same mistake as telling someone to build a Brazier that would not have helped. {@code TOO_MANY_CHOSEN}
 *       is therefore only ever reported when trimming the selection would actually work.
 * </ul>
 *
 * <p>Game-free and unit-tested, per the workspace rule.
 */
public enum ExtractionVerdict {
    /** The altar will do it. What it costs is {@link ExtractionCost}'s answer, not this one. */
    ALLOWED,

    /** Nothing is in the altar's slot. First, because every question after it is about an item. */
    NOTHING_IN_SLOT,

    /**
     * There is an item, and it carries nothing that can be pulled.
     *
     * <p>Distinct from {@link #NOTHING_CHOSEN} on purpose: one is "this item has nothing to give" and the other
     * is "you have not said what you want", and a player who put a plain pickaxe in the slot is not waiting to
     * be told to tick something.
     */
    NOTHING_TO_TAKE,

    /** The item has enchantments and none is selected. The altar does not guess which one you meant. */
    NOTHING_CHOSEN,

    /**
     * One of the chosen enchantments is a curse.
     *
     * <p>Section 6: curses come off by <b>forced extraction</b>, which is its own operation — it can fail, it
     * can be chosen to destroy rather than move, and it has a small chance of locking the curse on for good.
     * Letting an ordinary lossless extraction quietly launder a curse into the library would delete that whole
     * design, so this refusal exists before the feature it defers to does.
     */
    CURSED,

    /**
     * One of the chosen enchantments sits past its vanilla cap.
     *
     * <p>Section 5 allows this and says what it costs: an <b>expensive ritual with a real failure chance</b>,
     * where failure takes the price and leaves the item untouched. That is deliberately not this operation —
     * free movement of over-cap levels would make over-cap books the server economy and bypass the altar's cost
     * curve, which is the thing gating the whole mod, by trade. Until that ritual is built this is an honest
     * refusal rather than a silent omission.
     */
    OVER_CAP_NEEDS_RITUAL,

    /**
     * The room has no Unbinding Stone.
     *
     * <p>Section 14 gives that role extraction, and its <i>count</i> decides how many enchantments come off in
     * one ritual — so a room with none can take nothing at all. The first refusal here that is about the room
     * rather than the item.
     */
    NEEDS_UNBINDING_STONE,

    /**
     * The library cannot take a single one of them.
     *
     * <p>Shelves hold books and the room is out of space. Nothing is destroyed and nothing is dropped — section
     * 4 is explicit that a full library refuses rather than overflows — so the altar refuses too, and says so
     * before it offers a fix that would not work.
     */
    LIBRARY_FULL,

    /**
     * More enchantments are ticked than this room can pull in one ritual, or than the library has room for.
     *
     * <p>The one refusal on this list a player fixes without leaving the screen, which is why it is reported
     * only when that is true — see the class javadoc.
     */
    TOO_MANY_CHOSEN,

    /** Not enough essence. Section 5's price, half of it. */
    NOT_ENOUGH_ESSENCE,

    /**
     * Not enough experience — measured in <b>points</b>, not levels.
     *
     * <p>Last, and that is the whole of the third tier of the precedence rule. Both halves of the price are
     * things a player can go and get in an afternoon, so telling them about a shortfall is only useful once
     * everything that is <i>not</i> a shortfall has been ruled out.
     */
    NOT_ENOUGH_EXPERIENCE;

    /** Whether the altar will proceed. One place to ask, so no caller compares against the constant itself. */
    public boolean allowed() {
        return this == ALLOWED;
    }

    /**
     * The whole decision, from numbers a caller can gather without this class knowing what a world is.
     *
     * @param hasItem          whether the altar's slot holds anything.
     * @param extractable      how many enchantments the item carries that this operation could ever take.
     * @param chosen           how many of them the player has ticked.
     * @param anyChosenCursed  whether any ticked one is a curse.
     * @param anyChosenOverCap whether any ticked one sits past its own vanilla maximum.
     * @param allowance        enchantments per ritual, from the room's Unbinding Stones. Zero means none.
     * @param libraryFree      how many more books the room's shelves can hold.
     * @param essence          the player's essence balance.
     * @param essenceCost      what this selection costs in essence.
     * @param experience       the player's experience, in points.
     * @param experienceCost   what this selection costs in experience points.
     */
    public static ExtractionVerdict decide(boolean hasItem, int extractable, int chosen,
                                           boolean anyChosenCursed, boolean anyChosenOverCap,
                                           int allowance, int libraryFree,
                                           int essence, int essenceCost,
                                           int experience, int experienceCost) {
        if (!hasItem) {
            return NOTHING_IN_SLOT;
        }
        if (extractable <= 0) {
            return NOTHING_TO_TAKE;
        }
        if (chosen <= 0) {
            return NOTHING_CHOSEN;
        }
        if (anyChosenCursed) {
            return CURSED;
        }
        if (anyChosenOverCap) {
            return OVER_CAP_NEEDS_RITUAL;
        }
        if (allowance <= 0) {
            return NEEDS_UNBINDING_STONE;
        }
        if (libraryFree <= 0) {
            return LIBRARY_FULL;
        }
        if (chosen > Math.min(allowance, libraryFree)) {
            return TOO_MANY_CHOSEN;
        }
        if (essence < essenceCost) {
            return NOT_ENOUGH_ESSENCE;
        }
        if (experience < experienceCost) {
            return NOT_ENOUGH_EXPERIENCE;
        }
        return ALLOWED;
    }
}
