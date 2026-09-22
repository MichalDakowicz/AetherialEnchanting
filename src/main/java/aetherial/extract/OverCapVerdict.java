package aetherial.extract;

/**
 * Whether the altar will attempt section 5's <b>over-cap extraction ritual</b> — and, when it will not, which
 * reason the player is told.
 *
 * <p>The sibling of {@link ExtractionVerdict} rather than a mode of it, and that split is the design. The two
 * operations move the same substance off the same item into the same library and are otherwise not the same
 * thing at all: this one costs several times as much, takes a single enchantment rather than a batch, is gated
 * on the room's Brazier reach, and <b>can fail and keep the price</b>. Folding them into one enum would have
 * meant one precedence chain answering for two sets of rules, and half its constants unreachable from either
 * caller — the arrangement where a refusal a player sees and a branch nobody can reach look identical in the
 * source.
 *
 * <h2>The player is never in a mode</h2>
 *
 * <p>There is no toggle and no second tab. <b>Which operation a click is belongs to the rows that are
 * ticked</b>: an over-cap row selects the ritual, an ordinary row selects ordinary extraction, and the two
 * cannot be ticked together. A hidden mode is the shape of every accidental gamble ever shipped, and the
 * alternative is not a warning dialog — it is a button whose label, price and stated odds all change in front
 * of the player before they press it.
 *
 * <p>The server does not trust that, which is why {@link #NOT_OVER_CAP} exists at all: the screen cannot
 * produce a mixed selection, and a packet can.
 *
 * <h2>Precedence, inherited</h2>
 *
 * <p>The rule {@code UpgradeVerdict} set and {@code ExtractionVerdict} extended holds here unchanged: <b>say
 * what is true of the item, then what is true of the room, then what is true of the player's pockets</b>, since
 * each of those sounds more like a promise than the one before it. Two orderings inside it are decisions:
 *
 * <ul>
 *   <li><b>{@link #CURSED} before {@link #NOT_OVER_CAP}.</b> A cursed enchantment is never over-cap in
 *       practice — curses cap at one level and ship no ceiling — so it would otherwise be told the generic
 *       "that is not an over-cap level", which is true and useless. Section 6 has a door for it and the point
 *       of the sentence is to send the player to that door.
 *   <li><b>{@link #ONE_AT_A_TIME} before every gate about the room.</b> It is the one refusal on this list a
 *       player fixes without leaving the screen, and offering them a building project first when unticking a
 *       row would have done is the same mistake as telling someone to build a Brazier that would not have
 *       helped.
 * </ul>
 *
 * <p>Game-free and unit-tested, per the workspace rule.
 */
public enum OverCapVerdict {
    /** The altar will attempt it. Whether it <i>succeeds</i> is the dice's answer, not this one. */
    ALLOWED,

    /** Nothing is in the altar's slot. First, because every question after it is about an item. */
    NOTHING_IN_SLOT,

    /**
     * The item carries no over-cap level at all, so this ritual has nothing to do with it.
     *
     * <p>Distinct from {@link #NOTHING_CHOSEN} for the reason {@code ExtractionVerdict} separates its own pair:
     * one is "this item has nothing this ritual wants" and the other is "you have not said which", and a player
     * holding an ordinary pickaxe is not waiting to be told to tick something.
     */
    NOTHING_OVER_CAP,

    /** The item carries one and none is selected. The altar does not guess which one was meant. */
    NOTHING_CHOSEN,

    /**
     * A chosen enchantment is a curse.
     *
     * <p>Section 6's forced removal, which is its own ritual with its own failure and its own permanent-lock
     * chance. Letting this one launder a curse into the library at a merely expensive price would delete that
     * design before it is written, exactly as ordinary extraction refusing one does.
     */
    CURSED,

    /**
     * A chosen enchantment sits at or below its vanilla cap.
     *
     * <p>The mixed-selection refusal, and the reason the server rebuilds the selection rather than trusting it.
     * Ordinary extraction is cheaper, safer and batched; charging a ritual price for something that door takes
     * for a twentieth of it would be the altar quietly overcharging.
     */
    NOT_OVER_CAP,

    /**
     * More than one over-cap level is ticked.
     *
     * <p><b>One per ritual, and the failure chance is the whole argument.</b> A batch would have to be either
     * one roll deciding four enchantments — where a single unlucky number costs four of the most expensive
     * prices in the mod at once, which is the worst thing a gamble can feel like — or four rolls, which
     * produces a partial outcome, and section 5 forbids those: substance moved for some of a price and not for
     * the rest is the one result the whole ordering of this operation exists to make unreachable.
     *
     * <p>So the Unbinding Stone's <i>count</i> means nothing here, unlike in ordinary extraction where it is
     * the entire batch rule. Its presence still gates the operation, because section 14 gives that role
     * extraction and this is extraction.
     */
    ONE_AT_A_TIME,

    /** The room has no Unbinding Stone worth the name. The first refusal here about the room, not the item. */
    NEEDS_UNBINDING_STONE,

    /**
     * The room cannot reach that deep.
     *
     * <p><b>Section 5's own stated risk is the proof this gate belongs here</b>, and it is not an invention to
     * make the ritual feel harder. The section names exactly one danger — <i>over-cap books would become the
     * server economy and bypass the altar's cost curve, the thing gating the whole mod, by trade</i> — and the
     * altar's cost curve is gated by Brazier reach and nothing else ({@code UpgradeVerdict.NEEDS_MORE_BRAZIERS},
     * section 14). Without this rule a player with one Brazier buys a Sharpness VIII from a trader, pulls the
     * VIII into a book, and owns a level their room could never have made. That is the bypass, verbatim.
     *
     * <p>Measured with {@code RoomSurvey.steps} rather than {@code has}, for the same reason the upgrade gate
     * is: it is the depth rule, and a walled-in Brazier barely answers it. The two questions section 14 asks of
     * those blocks stay two questions.
     */
    NEEDS_MORE_BRAZIERS,

    /**
     * The library has no room for what would come off.
     *
     * <p>Asked even though the ritual may fail, and that is deliberate: a player who paid a ritual price and
     * won the roll must never then be told the shelves are full. Section 4 is explicit that a full library
     * refuses rather than overflows, so the refusal has to happen before the stake is placed.
     */
    LIBRARY_FULL,

    /** Not enough essence. Section 5's price, half of it — and here it is the stake, not the fee. */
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
     * @param carriedOverCap how many over-cap levels the item carries, ticked or not.
     * @param chosen         how many rows are ticked in total.
     * @param chosenOverCap  how many of those are over-cap. Below {@code chosen} means a mixed selection.
     * @param anyChosenCursed whether a ticked one is a curse.
     * @param deepestChosen  the greatest depth past cap among the ticked ones, which is what the room's reach
     *                       is measured against. Only meaningful once {@link #ONE_AT_A_TIME} has been ruled
     *                       out, and taking the deepest rather than the only one keeps it a true statement if
     *                       that rule is ever relaxed.
     */
    public record Choice(int carriedOverCap, int chosen, int chosenOverCap, boolean anyChosenCursed,
                         int deepestChosen) {}

    /**
     * What the ritual costs and what the player has, in both currencies.
     *
     * <p>The same shape as {@code ExtractionVerdict.Price} and deliberately not shared with it: the figures
     * come from a different function, and a record used by both would invite a caller to build one with the
     * wrong one of the two.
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
     * @param allowance    ordinary extraction's batch figure, used here only as a presence test — see
     *                     {@link #ONE_AT_A_TIME} for why the count itself buys nothing.
     * @param brazierReach whole steps of the Brazier role, from {@code RoomSurvey.steps}.
     * @param libraryFree  how many more books the room's shelves can hold.
     */
    public static OverCapVerdict decide(boolean hasItem, Choice choice, int allowance, int brazierReach,
                                        int libraryFree, Price price) {
        if (!hasItem) {
            return NOTHING_IN_SLOT;
        }
        if (choice.carriedOverCap() <= 0) {
            return NOTHING_OVER_CAP;
        }
        if (choice.chosen() <= 0) {
            return NOTHING_CHOSEN;
        }
        if (choice.anyChosenCursed()) {
            return CURSED;
        }
        if (choice.chosenOverCap() < choice.chosen()) {
            return NOT_OVER_CAP;
        }
        if (choice.chosen() > 1) {
            return ONE_AT_A_TIME;
        }
        if (allowance <= 0) {
            return NEEDS_UNBINDING_STONE;
        }
        if (choice.deepestChosen() > brazierReach) {
            return NEEDS_MORE_BRAZIERS;
        }
        if (libraryFree <= 0) {
            return LIBRARY_FULL;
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
