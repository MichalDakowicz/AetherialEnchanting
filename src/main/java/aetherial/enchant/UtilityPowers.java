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

    private UtilityPowers() {}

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
