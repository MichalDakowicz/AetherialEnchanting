package aetherial.curse;

/**
 * Whether the altar will force a curse off an item — and, when it will not, which reason the player is told.
 *
 * <p>The third of the mod's verdict classes and the third sibling rather than a mode of either: ordinary
 * extraction, section 5's over-cap ritual and this one move the same substance off the same item and agree
 * about almost nothing else. This one is free of a level entirely, is gated on a different component, and has
 * an outcome the other two do not — {@link #LOCKED}, which is a refusal <i>caused by a previous attempt at the
 * same operation</i> and has no analogue anywhere in the mod.
 *
 * <p>Which operation a click belongs to is derived from the rows that are ticked, exactly as it is for the
 * over-cap ritual: a cursed row selects this one, and the three kinds of row cannot be ticked together. See
 * {@code AltarMenu} for why there is no mode toggle anywhere in this screen.
 *
 * <h2>Precedence, inherited</h2>
 *
 * <p>The rule the other two follow holds unchanged — <b>what is true of the item, then of the room, then of the
 * player's pockets</b>. Two orderings inside it are decisions:
 *
 * <ul>
 *   <li><b>{@link #LOCKED} before every gate about the room.</b> It is the only refusal on this list that no
 *       amount of building, essence or patience will ever change, so offering a fix first would be the altar
 *       promising something it knows is impossible. It is the cruellest sentence the mod can produce and it has
 *       to be the first one said.
 *   <li><b>{@link #LIBRARY_FULL} only when the fate is {@link CurseFate#MOVED}.</b> Destroying a curse needs
 *       nowhere to put it, so a full library is simply not a fact about that operation — and telling a player
 *       to clear a shelf they are not going to use is the same mistake as naming a Brazier that would not have
 *       helped.
 * </ul>
 *
 * <p>Game-free and unit-tested, per the workspace rule.
 */
public enum CurseVerdict {
    /** The altar will attempt it. Whether it <i>succeeds</i>, and what a failure costs, is the dice's answer. */
    ALLOWED,

    /** Nothing is in the altar's slot. First, because every question after it is about an item. */
    NOTHING_IN_SLOT,

    /** The item carries no curse, so this ritual has nothing to do with it. */
    NO_CURSE,

    /** The item carries one and none is selected. The altar does not guess which one was meant. */
    NOTHING_CHOSEN,

    /**
     * A chosen enchantment is not a curse.
     *
     * <p>The mixed-selection refusal. The screen cannot build one and a packet can, which is why the server
     * rebuilds the selection from its own copy of the stack rather than trusting what arrived.
     */
    NOT_A_CURSE,

    /**
     * More than one curse is ticked.
     *
     * <p>One per ritual, and the lock is the argument rather than the price. A batch would have to attribute a
     * single bad roll to one of several curses or to all of them, and section 6's lock is a thing that happens
     * to <i>a</i> curse — an item that lost four at once to one unlucky number would be four times the
     * punishment the section describes, arrived at by an implementation detail.
     */
    ONE_AT_A_TIME,

    /**
     * This curse is locked onto the item and no further ritual will ever remove it.
     *
     * <p>Section 6's harshest outcome, met a second time. <b>It is stated as its own refusal rather than folded
     * into "nothing to take"</b>, because the player has to be told that the thing they are looking at is
     * permanent — an item that silently stopped being purgeable would read as a bug, and a player who did not
     * understand why would keep paying to find out.
     */
    LOCKED,

    /**
     * The room has no Warding Obelisk.
     *
     * <p>Section 14 gives that role curse purging, and its count scales the odds twice over — the purge's own
     * chance, and the cut to the permanent-lock chance. A room with none can do nothing here at all.
     */
    NEEDS_WARDING_OBELISK,

    /** The library has nowhere to put it, and the player asked for it to be moved rather than destroyed. */
    LIBRARY_FULL,

    /** A book fate was chosen, but no ordinary book is available in the room's book storage. */
    NEEDS_BLANK_BOOK,

    /** Not enough essence. Section 6's price, half of it — and a stake, since a failure keeps it. */
    NOT_ENOUGH_ESSENCE,

    /** Not enough experience, in <b>points</b>. Last, which is the whole of the third tier of the rule. */
    NOT_ENOUGH_EXPERIENCE;

    /** Whether the altar will attempt it. One place to ask, so no caller compares against the constant. */
    public boolean allowed() {
        return this == ALLOWED;
    }

    /**
     * What the item carries and what the player picked out of it.
     *
     * @param carriedCurses    how many curses the item carries, ticked or not.
     * @param chosen           how many rows are ticked in total.
     * @param chosenCurses     how many of those are curses. Below {@code chosen} means a mixed selection.
     * @param anyChosenLocked  whether a ticked curse has already been locked on by a previous attempt.
     */
    public record Choice(int carriedCurses, int chosen, int chosenCurses, boolean anyChosenLocked) {}

    /**
     * What the ritual stakes and what the player has, in both currencies.
     *
     * <p>A third record of the same shape as the other two operations', and deliberately not shared with
     * either: the figures come from a different function, and one record used by all three would invite a
     * caller to fill it from the wrong one.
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
     * @param hasItem      whether the altar's slot holds anything.
     * @param fate         what the player chose should happen to the curse. Only {@link CurseFate#MOVED} makes
     *                     the library's free space a fact about this operation at all.
     * @param obeliskSteps whole steps of the Warding Obelisk role, from {@code RoomSurvey.steps}.
     * @param libraryFree  how many more books the room's shelves can hold.
     */
    public static CurseVerdict decide(boolean hasItem, Choice choice, CurseFate fate, int obeliskSteps,
                                      int libraryFree, int blankBooks, Price price) {
        if (!hasItem) {
            return NOTHING_IN_SLOT;
        }
        if (choice.carriedCurses() <= 0) {
            return NO_CURSE;
        }
        if (choice.chosen() <= 0) {
            return NOTHING_CHOSEN;
        }
        if (choice.chosenCurses() < choice.chosen()) {
            return NOT_A_CURSE;
        }
        if (choice.chosen() > 1) {
            return ONE_AT_A_TIME;
        }
        if (choice.anyChosenLocked()) {
            return LOCKED;
        }
        if (obeliskSteps <= 0) {
            return NEEDS_WARDING_OBELISK;
        }
        if (fate.needsLibrarySpace() && libraryFree <= 0) {
            return LIBRARY_FULL;
        }
        if (fate == CurseFate.TO_BOOK && blankBooks <= 0) {
            return NEEDS_BLANK_BOOK;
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
