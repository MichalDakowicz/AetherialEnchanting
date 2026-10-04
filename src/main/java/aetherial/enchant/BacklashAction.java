package aetherial.enchant;

/**
 * The kinds of use a backlash can attach to.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule.
 *
 * <p><b>This enum exists because "per use" turned out to be too coarse.</b> Section 8 says an over-cap
 * enchantment has a chance of backlash per use, and the first reading of that — roll everything on the item
 * every time the item does anything — falls apart against section 7's own table: Protection's backlash is that
 * an incoming hit lands unreduced, and a chestplate is not swung. Rolling it on a sword swing would fizzle the
 * swing for an enchantment with nothing to do with it, and the player would have no way to understand why.
 *
 * <p>So every enchantment declares which actions its backlash belongs to, and an enchantment whose action does
 * not match is <b>not rolled at all</b> rather than rolled and left without a consequence. The difference
 * matters: a roll that fires with no flavour still fizzles the action and still spends integrity, which is the
 * punishment without the explanation.
 */
public enum BacklashAction {
    /**
     * Striking something with the item in hand. Sharpness, Smite, Bane of Arthropods, Fire Aspect, Knockback
     * and Looting all land here — Looting because its backlash consumes a <em>mob</em> drop, which is a thing
     * that happens on a kill rather than on a block.
     */
    MELEE_ATTACK,

    /** Loosing a projectile. Power and Punch misfire; Aim Assist can lose its lock. */
    PROJECTILE_LOOSE,

    /** Breaking a block. Efficiency and Fortune. */
    BLOCK_BREAK,

    /**
     * Taking a hit while wearing or holding the item.
     *
     * <p>The one action the player does not choose, which is why the enchantments here are the two defensive
     * ones: Protection, whose backlash is that the reduction simply does not happen, and Thorns, whose backlash
     * turns inward. "Fizzling" here means the item's protective effect does not fire, not that the damage is
     * cancelled — the hit is the thing that went through.
     */
    INCOMING_DAMAGE,

    /**
     * Dying while carrying the item. Soulbound, and so far only Soulbound.
     *
     * <p><b>A use the player does not perform, and the fifth action only because one enchantment needed it.</b>
     * Soulbound has no swing, no shot and no block: the thing it does happens when its owner dies, so that is
     * the only moment there is to roll on. Without this action the enchantment could not be dangerous at all,
     * and section 9 makes the backlash the reason a utility power earns its place.
     *
     * <p>"Fizzling" here does <b>not</b> mean the item is lost. The user settled what it means instead: the
     * item still comes back, and it comes back <i>spent</i> — see {@link BacklashFlavour#RETURNED_SPENT}.
     * Destroying it would make the enchantment worse than not having it, which no other row in the table does.
     */
    ON_DEATH,

    /** Starting an over-cap Airborn hover, rather than every airborne tick or ordinary mining. */
    HOVER,

    /** Ricochet's first impact with an eligible redirect target. */
    PROJECTILE_REDIRECT,

    /** One deliberate shears interaction, including all sheep in Shepherd's group. */
    SHEAR,

    /** A successful Prospector activation after mining, rather than another use of its pickaxe. */
    ORE_REVEAL
}
