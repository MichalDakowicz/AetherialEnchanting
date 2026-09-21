package aetherial.enchant;

/**
 * The numbers behind section 9's utility powers, and the one home for them.
 *
 * <p>Vein mining and auto-smelt. Section 9 admits what these are: they <i>"drift from the enchanting fantasy
 * and compete with mods players already have"</i>, and they earn their place on one thing — the backlash. For
 * both of them that is the same consequence the table already gives Fortune, {@link BacklashFlavour#CONSUME_DROP}
 * on a {@link BacklashAction#BLOCK_BREAK}, which the user settled as a <b>slip</b>: the block survives, its
 * mining progress is lost, and the tool takes a brief cooldown. Neither of these needed a new consequence
 * inventing, and neither adds a line to {@link BacklashEffects}.
 *
 * <p><b>Provisional</b>, in the same sense as {@link NativePowers}' and {@link BacklashChance}'s, and gathered
 * here rather than written where they are used so that a tuning pass is one file. Section 9 gives these two a
 * single sentence between them and no figures at all.
 *
 * <p>Game-free and unit-tested.
 */
public final class UtilityPowers {
    /**
     * Extra blocks a vein-mining tool takes per level, on top of the one the player struck.
     *
     * <p>Deliberately small. The enchantment is meant to save a player from mining a vein one block at a time,
     * not to hollow out a chamber: a whole large iron vein at the top level is the intended ceiling, and
     * anything past that turns a pickaxe into a quarry and makes the integrity pool irrelevant, since one swing
     * would pay for an afternoon of ore.
     *
     * <p>It multiplies rather than adds a flat amount because the level is the only dial the enchantment has —
     * see {@link #veinLimit}.
     */
    public static final int VEIN_BLOCKS_PER_LEVEL = 4;

    /**
     * Share of an item's total durability burned off when Soulbound backlashes.
     *
     * <p>The user's rule is that the item comes back <b>damaged and at zero integrity</b>, and this is the
     * damaged half. Severe on purpose — most of the bar — because the enchantment's promise is that the item
     * survives, and a backlash that took a scratch off it would not be felt against the thing it just saved.
     * A <i>share</i> rather than a flat number, so it means the same on a wooden pickaxe and on netherite.
     *
     * <p><b>Never the whole bar.</b> Breaking the item would be the one consequence in section 7's table that
     * leaves a player worse off for having owned an enchantment, and it would destroy the integrity pool this
     * backlash is supposed to be emptying rather than deleting.
     */
    public static final float SOULBOUND_DAMAGE_SHARE = 0.9F;

    private UtilityPowers() {}

    /**
     * How much damage a spent Soulbound item arrives with, given its maximum.
     *
     * <p>Clamped to one short of the maximum, which is what keeps "damaged" from meaning "broken". An item with
     * no durability at all — a book, a totem — takes nothing, and the zero-integrity half of the backlash is
     * the whole of what happens to it.
     */
    public static int soulboundDamage(int maxDamage) {
        if (maxDamage <= 0) {
            return 0;
        }
        return Math.min(maxDamage - 1, Math.round(maxDamage * SOULBOUND_DAMAGE_SHARE));
    }

    /**
     * How many extra blocks vein mining takes at this level.
     *
     * <p>Zero at level zero rather than a floor, because an enchantment that is not on the item must reach no
     * blocks at all — and {@code VeinFill} is documented to ask the world nothing for a limit of zero, so the
     * absent case costs nothing rather than merely doing nothing.
     */
    public static int veinLimit(int level) {
        if (level <= 0) {
            return 0;
        }
        return VEIN_BLOCKS_PER_LEVEL * level;
    }
}
