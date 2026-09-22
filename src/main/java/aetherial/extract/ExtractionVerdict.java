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
     * There is an item, and it carries no enchantments at all.
     *
     * <p>Distinct from {@link #NOTHING_CHOSEN} on purpose: one is "this item has nothing to give" and the other
     * is "you have not said what you want", and a player who put a plain pickaxe in the slot is not waiting to
     * be told to tick something.
     *
     * <p><b>Narrower than it first was, and a gametest is why.</b> It used to mean "nothing on this is
     * takeable", which made a cursed-only sword answer "nothing on this to take" — false in the way that
     * matters, since there is something on it and the player needs to go and find the other door. An item whose
     * every enchantment is refused now gets the reason it is refused for.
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
     * curve, which is the thing gating the whole mod, by trade.
     *
     * <p><b>That ritual is now built</b> — {@link OverCapVerdict} and {@code AeOverCapExtraction} — so this has
     * stopped being an honest gap and become a signpost. It fires when an over-cap row is ticked alongside
     * ordinary ones, which is the one selection neither operation will take: this one because the price and the
     * risk are wrong for it, and the ritual because it moves one enchantment at a time.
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
     * What the item carries and what the player picked out of it.
     *
     * <p>A record rather than seven parameters, because the two things that go wrong with a list that long are
     * both silent: a pair of adjacent {@code boolean}s swapped at a call site, and a reader who cannot tell
     * which of them is about the whole item and which is about the selection. That distinction is the one this
     * class turns on, so it is in the field names.
     *
     * @param carried           every enchantment on the item, takeable or not.
     * @param takeable          how many of those ordinary extraction could ever move.
     * @param chosen            how many the player ticked.
     * @param anyChosenCursed   whether a ticked one is a curse.
     * @param anyChosenOverCap  whether a ticked one sits past its own vanilla maximum.
     * @param anyCarriedCursed  whether the item carries a curse at all, ticked or not.
     * @param anyCarriedOverCap whether it carries an over-cap level at all, ticked or not.
     */
    public record Choice(int carried, int takeable, int chosen,
                         boolean anyChosenCursed, boolean anyChosenOverCap,
                         boolean anyCarriedCursed, boolean anyCarriedOverCap) {}

    /**
     * What the ritual costs and what the player has, in both currencies.
     *
     * @param essence        the banked balance.
     * @param essenceCost    what this selection costs of it.
     * @param experience     the player's experience, in <b>points</b> — see {@link ExperiencePoints}.
     * @param experienceCost what this selection costs of that.
     */
    public record Price(int essence, int essenceCost, int experience, int experienceCost) {
        private boolean canAffordEssence() {
            return this.essence >= this.essenceCost;
        }

        private boolean canAffordExperience() {
            return this.experience >= this.experienceCost;
        }
    }

    /**
     * The whole decision, from numbers a caller can gather without this class knowing what a world is.
     *
     * @param hasItem     whether the altar's slot holds anything.
     * @param allowance   enchantments per ritual, from the room's Unbinding Stones. Zero means none.
     * @param libraryFree how many more books the room's shelves can hold.
     */
    public static ExtractionVerdict decide(boolean hasItem, Choice choice, int allowance, int libraryFree,
                                           Price price) {
        if (!hasItem) {
            return NOTHING_IN_SLOT;
        }
        if (choice.carried() <= 0) {
            return NOTHING_TO_TAKE;
        }
        if (choice.anyChosenCursed()) {
            return CURSED;
        }
        if (choice.anyChosenOverCap()) {
            return OVER_CAP_NEEDS_RITUAL;
        }

        // An item whose every enchantment is refused is explained rather than dismissed, and this is the one
        // branch that does not read off the selection. It cannot: the screen will not let a curse or an
        // over-cap level be ticked, so a cursed-only item arrives here with nothing chosen and would otherwise
        // be told "nothing on this to take" -- which is false in the way that matters, because there IS
        // something on it and the player needs to know which other door to go and find.
        if (choice.takeable() <= 0) {
            if (choice.anyCarriedCursed()) {
                return CURSED;
            }
            return choice.anyCarriedOverCap() ? OVER_CAP_NEEDS_RITUAL : NOTHING_TO_TAKE;
        }

        if (choice.chosen() <= 0) {
            return NOTHING_CHOSEN;
        }
        if (allowance <= 0) {
            return NEEDS_UNBINDING_STONE;
        }
        if (libraryFree <= 0) {
            return LIBRARY_FULL;
        }
        if (choice.chosen() > Math.min(allowance, libraryFree)) {
            return TOO_MANY_CHOSEN;
        }
        if (!price.canAffordEssence()) {
            return NOT_ENOUGH_ESSENCE;
        }
        if (!price.canAffordExperience()) {
            return NOT_ENOUGH_EXPERIENCE;
        }
        return ALLOWED;
    }
}
