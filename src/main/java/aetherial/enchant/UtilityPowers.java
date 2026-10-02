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
     * The exponent vein mining's first level reaches with: {@code 2^3}, so eight blocks.
     *
     * <p><b>The reach doubles with each level</b> — 8, 16, 32 — rather than rising by a fixed step. That is the
     * user's own shape and it is the right one for this enchantment: a linear +4 makes level three feel like a
     * slightly better level one, while doubling makes each tier a different tool. Eight is most of a small iron
     * vein, thirty-two is a large one and then some.
     */
    public static final int VEIN_FIRST_EXPONENT = 3;

    /**
     * The largest exponent the reach may reach, whatever level is asked for.
     *
     * <p><b>A safety rail, not a balance number.</b> Vein mining ships at three levels and files no ceiling, so
     * nothing in this mod takes it higher — but a datapack can, and the walk is a breadth-first search with a
     * block-state read per neighbour. Left uncapped, a level of twenty would ask for {@code 2^22} blocks and
     * hang the server on one swing. Twelve is 4,096, which is far past anything playable and still finite.
     */
    public static final int VEIN_MAX_EXPONENT = 12;

    /**
     * Share of an item's total durability burned off when Soulbound backlashes.
     *
     * <p>The reviewed item comes back with 10% maximum integrity and about 75% durability wear; this is the
     * damaged half. Severe on purpose — most of the bar — because the enchantment's promise is that the item
     * survives, and a backlash that took a scratch off it would not be felt against the thing it just saved.
     * A <i>share</i> rather than a flat number, so it means the same on a wooden pickaxe and on netherite.
     *
     * <p><b>Never the whole bar.</b> Breaking the item would be the one consequence in section 7's table that
     * leaves a player worse off for having owned an enchantment, and it would destroy the integrity pool this
     * backlash is supposed to be emptying rather than deleting.
     */
    public static final float SOULBOUND_DAMAGE_SHARE = 0.75F;

    private UtilityPowers() {}

    /**
     * How much damage a spent Soulbound item arrives with, given its maximum.
     *
     * <p>Clamped to one short of the maximum, which is what keeps "damaged" from meaning "broken". An item with
     * no durability at all — a book, a totem — takes nothing, and the zero-integrity half of the backlash is
     * the whole of its durability consequence.
     */
    public static int soulboundDamage(int maxDamage) {
        if (maxDamage <= 0) {
            return 0;
        }
        return Math.min(maxDamage - 1, Math.round(maxDamage * SOULBOUND_DAMAGE_SHARE));
    }

    /**
     * How many extra blocks vein mining takes at this level: {@code 2^(level + 2)}, capped.
     *
     * <p>Eight at one, sixteen at two, thirty-two at three. Zero at level zero rather than a floor, because an
     * enchantment that is not on the item must reach no blocks at all — and {@code VeinFill} is documented to
     * ask the world nothing for a limit of zero, so the absent case costs nothing rather than merely doing
     * nothing.
     *
     * <p>The exponent is clamped by {@link #VEIN_MAX_EXPONENT} before the shift, which is what keeps a
     * datapack-granted level from overflowing the shift or hanging a scan. A left shift of 32 or more is
     * undefined in Java rather than large, so the clamp is correctness and not only caution.
     */
    public static int veinLimit(int level) {
        if (level <= 0) {
            return 0;
        }
        // The level is clamped BEFORE anything is added to it, and that ordering is the whole of this line.
        // Clamping the exponent afterwards reads identically and is wrong: level + 2 overflows int for a level
        // near Integer.MAX_VALUE, Math.min then happily returns the negative, and Java masks a negative shift
        // distance to its low five bits -- so 1 << that is some small number rather than the cap. The
        // enchantment would silently get weaker the more absurd the level, which is the funniest possible bug
        // and the hardest to notice.
        int exponent = Math.min(level, VEIN_MAX_EXPONENT) + VEIN_FIRST_EXPONENT - 1;
        return 1 << Math.min(exponent, VEIN_MAX_EXPONENT);
    }
}
