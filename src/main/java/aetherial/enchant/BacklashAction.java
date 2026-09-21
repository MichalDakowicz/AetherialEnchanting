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

    /** Loosing a projectile. Power and Punch, whose backlash misfires the bow and eats the arrow. */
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
    INCOMING_DAMAGE
}
