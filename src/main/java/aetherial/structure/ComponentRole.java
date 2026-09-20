package aetherial.structure;

/**
 * The component types a room can be built out of, and what each one does to the numbers.
 *
 * <p>Section 14 of the spec is the roster. What this enum adds is the pairing the roster only implies: each
 * role feeds exactly one {@link Contribution}, and <b>which one is a property of the role rather than a
 * decision at the call site</b>. That is deliberate. {@link StructureCurve} was written with two separate
 * functions precisely so that choosing wrongly for a new component type would have to be a visible decision;
 * putting the choice here is what makes it visible, because a role that picks the wrong one is a one-line diff
 * in a file about roles instead of a subtle mistake buried in a scan.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule — the block that carries a
 * role and the tag that identifies it live in the registry layer, and nothing here needs to know either.
 *
 * <p><b>The altar is not in this enum.</b> It is what the components are measured from, not one of them, and
 * giving it a role would invite code that asks the altar how much it contributes to itself.
 */
public enum ComponentRole {
    /** Extraction. Count decides how many enchantments come off an item in one ritual. */
    UNBINDING_STONE("unbinding_stone", Contribution.POWER, true),

    /** Application. Count decides how many offerings fuse into the altar's item in one ritual. */
    PEDESTAL("pedestal", Contribution.POWER, true),

    /**
     * The library. Count decides how many books it holds, <b>and this is the one role on the capacity curve</b>.
     *
     * <p>Linear, counted, and never dimmed by obstruction: a shelf always stores the same amount, so a player
     * can count shelves and know their capacity the way they can with chests. See section 14, and
     * {@link StructureCurve#capacity}.
     */
    SHELF("shelf", Contribution.CAPACITY, true),

    /**
     * Over-cap depth, and integrity refill. Count decides how far past the cap the altar can reach.
     *
     * <p>The roster is built around this one: Sharpness VIII is unlocked by a visibly bigger, hotter room
     * rather than by a recipe, which is what makes free placement pay for itself.
     */
    BRAZIER("brazier", Contribution.POWER, true),

    /** Curse purging. Count decides the purge odds, and cuts the chance of locking a curse on permanently. */
    WARDING_OBELISK("warding_obelisk", Contribution.POWER, true),

    /**
     * The cheap tier — amethyst, candles and lanterns. <b>The one role with no block of this mod's own.</b>
     *
     * <p>Section 14 makes it a tag of blocks that already exist, so that filling a hall does not mean placing
     * expensive functional blocks nobody needs and so that decoration a player already placed starts counting.
     * That is also why it must be found by tag: these are vanilla's blocks, and this mod cannot own them.
     *
     * <p><b>It unlocks nothing, and that is what separates it from every role above.</b> Each of those grants a
     * capability and scales it; ambience grants none. What it does instead is make the rituals you can already
     * perform go better — faster, cheaper, and with whatever quirks the process grows. So a beautiful room is
     * rewarded without becoming a requirement, and a player who has not decorated is slower rather than
     * blocked.
     */
    AMBIENCE("ambience", Contribution.PROCESS, false);

    /** What a role's count is measured on, and what the resulting number means. */
    public enum Contribution {
        /**
         * A capability's scale. Diminishing and uncapped, and dimmed by obstruction.
         * {@link StructureCurve#strength}.
         */
        POWER,

        /**
         * Storage. Linear in whole components, and <b>never dimmed</b>. {@link StructureCurve#capacity}.
         */
        CAPACITY,

        /**
         * How well a ritual runs rather than what it can do — speed, cost, and the quirks that refine the
         * process. On the same diminishing curve as {@link #POWER} and dimmed the same way, because a room
         * flooded with five hundred candles must not run rituals five hundred times better, and a candle
         * behind a wall is as much use to the room as any other component behind a wall.
         *
         * <p>Kept separate from {@code POWER} despite sharing a curve, because the thing it feeds is different
         * in kind: no amount of it unlocks an operation. Merging the two would let a hall of candles stand in
         * for a Brazier, which is precisely the progression section 14 is built to make legible.
         */
        PROCESS
    }

    private final String name;
    private final Contribution contribution;
    private final boolean hasOwnBlock;

    ComponentRole(String name, Contribution contribution, boolean hasOwnBlock) {
        this.name = name;
        this.contribution = contribution;
        this.hasOwnBlock = hasOwnBlock;
    }

    /**
     * The role's name, which is also its tag's path and — for every role but {@link #AMBIENCE} — its block's
     * registry path.
     *
     * <p>One string rather than three is the point: a component is found by tag so a datapack can add blocks
     * to a role, and deriving the tag from the role means the block, the tag and the enum constant cannot be
     * renamed apart from one another.
     */
    public String componentName() {
        return this.name;
    }

    public Contribution contribution() {
        return this.contribution;
    }

    /**
     * Whether this mod registers a block for this role.
     *
     * <p>False only for {@link #AMBIENCE}, whose members are vanilla's blocks. The registry layer uses this to
     * tell "no block yet" from "no block ever", so a role added without one is caught rather than silently
     * contributing nothing to every room in every world.
     */
    public boolean hasOwnBlock() {
        return this.hasOwnBlock;
    }

    /**
     * Whether this role's count is weighed by obstruction before the curve sees it.
     *
     * <p>Everything except storage. Section 2's dimming rule is about what a component contributes, and a
     * shelf's capacity is not a contribution of that kind — it is a fixed number of books that no geometry
     * changes.
     */
    public boolean isDimmedByObstruction() {
        return this.contribution != Contribution.CAPACITY;
    }

    /** Whether reaching a count of this role unlocks an operation, as opposed to merely improving one. */
    public boolean unlocksCapability() {
        return this.contribution != Contribution.PROCESS;
    }
}
