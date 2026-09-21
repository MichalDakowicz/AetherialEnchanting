package aetherial.enchant;

/**
 * Whether the altar will push one enchantment up one level, and — when it will not — <b>which</b> reason the
 * player is told.
 *
 * <p>{@link OverCapWriter} already answers the first half, as a bare {@code boolean}. That is right for the
 * thing that writes the component and wrong for everything else: a GUI cannot show a {@code false}, and the
 * four quite different situations behind it are the difference between "build a Brazier", "put this on the
 * anvil first" and "this is as far as this enchantment goes". So the reason is a first-class answer, and this
 * enum is the one place the mod decides what it is.
 *
 * <h2>Precedence is the point, not the list</h2>
 *
 * <p>Several of these are true at once all the time — an unenchanted stick in a room with no Brazier fails
 * four of them — and the surface shows <b>one</b> sentence. Getting the order wrong does not break anything; it
 * tells the player to go and build something that would not have helped, which is worse than saying nothing.
 * The order below is fixed and tested, and the rule behind it is: <b>say what is true of the item before what
 * is true of the room</b>, because only the second kind sounds like a promise.
 *
 * <p>{@link #AT_CEILING} before {@link #NEEDS_BRAZIER} is the case that makes that concrete. Both are true for
 * a maxed Sharpness in a Brazier-less room, and answering "you need a Brazier" implies that building one would
 * raise it. It would not. There is nowhere left to go, and that is the honest answer whatever the room is.
 *
 * <p>Game-free and unit-tested, per the workspace rule — it takes two {@code int}s and three {@code boolean}s
 * and returns a constant.
 */
public enum UpgradeVerdict {
    /** The altar will do it. Nothing here says what it costs — see the class javadoc on the caller. */
    ALLOWED,

    /**
     * The stack cannot carry enchantments at all.
     *
     * <p>First, because it is true of the item regardless of which enchantment was asked about, and because
     * every check after it would be asking a question about an object that cannot answer.
     */
    NOT_ENCHANTABLE,

    /** The chosen enchantment is not on the item. The altar raises what is there; it does not apply. */
    NOT_PRESENT,

    /**
     * The enchantment is below its own vanilla maximum, so the anvil and the enchanting table still have work
     * to do on it.
     *
     * <p>A design rule rather than an arithmetic one — see {@link OverCap#isAltarEligible} — and the reason the
     * altar is not a shortcut around vanilla's own progression.
     */
    BELOW_VANILLA_CAP,

    /** The enchantment is at the ceiling declared for it. An enchantment with no ceiling filed lands here too. */
    AT_CEILING,

    /**
     * The room has no Brazier, and the level being created is one that can backlash.
     *
     * <p>Section 14's rule, and the only refusal here that is about the room rather than the item: <i>anything
     * that can backlash needs a Brazier to create or apply</i>, because the Brazier is also the only way to
     * refill integrity. Enforcing it here is what keeps "anyone holding an item that drains integrity has a
     * Brazier" true by construction rather than by hope.
     */
    NEEDS_BRAZIER;

    /** Whether the altar will go ahead. */
    public boolean isAllowed() {
        return this == ALLOWED;
    }

    /**
     * The altar's answer for one enchantment on one item in one room.
     *
     * @param canStoreEnchantments whether the stack can carry an enchantment component at all.
     * @param currentLevel         the level the enchantment sits at now. Zero or less means it is absent.
     * @param vanillaMaxLevel      the enchantment's own {@code max_level}.
     * @param declaredCeiling      how far this mod's datapack says it may be pushed. Equal to the vanilla
     *                             maximum when nothing is declared, which is what makes an undeclared
     *                             enchantment land on {@link #AT_CEILING} rather than on a special case.
     * @param raisedCanBacklash    whether the level this would <b>create</b> is one that can backlash — the
     *                             raised level, never the current one. Section 14 gates creating the dangerous
     *                             thing, so an enchantment that is safe at V and dangerous at VI needs the
     *                             Brazier on the way up, not afterwards.
     * @param roomHasBrazier       whether the surveyed room contains at least one.
     */
    public static UpgradeVerdict of(boolean canStoreEnchantments,
                                    int currentLevel,
                                    int vanillaMaxLevel,
                                    int declaredCeiling,
                                    boolean raisedCanBacklash,
                                    boolean roomHasBrazier) {
        if (!canStoreEnchantments) {
            return NOT_ENCHANTABLE;
        }
        if (currentLevel <= 0) {
            return NOT_PRESENT;
        }
        if (currentLevel < vanillaMaxLevel) {
            return BELOW_VANILLA_CAP;
        }
        if (!OverCap.isBelowCeiling(currentLevel, vanillaMaxLevel, declaredCeiling)) {
            return AT_CEILING;
        }
        if (raisedCanBacklash && !roomHasBrazier) {
            return NEEDS_BRAZIER;
        }
        return ALLOWED;
    }
}
