package aetherial.tooltip;

import aetherial.AeColours;

/**
 * What colour an enchantment line is, split into its two halves.
 *
 * <p>Section 11 of the spec asks for name and numeral to be coloured <b>separately</b>, and that split is the
 * whole answer to "separate tier and enchant colour" — given that tier <i>is</i> the level, the numeral is
 * where tier lives:
 *
 * <ul>
 *   <li><b>The name</b> marks the reviewed Aetherial category. Standard enchantments keep vanilla gray,
 *       including this mod's Standard powers and vanilla enchantments pushed beyond their cap. The old
 *       namespace-based rule incorrectly painted every mod enchantment violet after the category review.
 *   <li><b>The numeral</b> carries the danger, deepening the further past the cap it sits.
 * </ul>
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule, so the ramp can be tested
 * without a game — and necessarily so, because the mixin that calls it runs on a dedicated server as well as
 * on a client.
 *
 * <p>The colours themselves live in {@link AeColours} and are settled (still-open 24). What is decided here is
 * the shape of the ramp rather than its ends, which is why a retune of either is a change to one file.
 */
public final class EnchantmentTint {
    /**
     * The depth past the cap at which the numeral stops deepening.
     *
     * <p>Three, from the spec's own example: "VI pale, VIII vivid". For an enchantment vanilla caps at V that
     * is depth 1 to depth 3, so the ramp is spent by the third borrowed level. Settled with the colours
     * themselves under still-open 24, after the ramp was looked at in a client.
     *
     * <p><b>The known cost, and the alternative that lost.</b> Unbreaking is declared to X against a vanilla cap
     * of III, so its depths 4 through 7 all sit at full danger and the colour stops distinguishing them. The
     * alternative was to normalise the ramp against each enchantment's own declared ceiling, which would spread
     * it evenly across every ladder — and it was rejected on two counts. It would need the ceiling registry,
     * which means a {@code RegistryAccess} that {@code getFullname} is never handed; and it would mean the same
     * numeral on two different items meant two different amounts of danger, which is precisely the comparison a
     * colour is there to let a player make. A saturating ramp keeps the colour honest across items and leaves
     * the remaining gradation to the numeral itself, which is still counting upward.
     */
    public static final int SATURATION_DEPTH = 3;

    private EnchantmentTint() {}

    /**
     * The colour of the level numeral, from how far past the vanilla cap the level sits.
     *
     * <p>Total rather than partial: a depth of zero or less answers with vanilla's own gray. The caller is
     * expected not to ask in that case — recolouring a line the mod has nothing to say about would fight every
     * other enchantment mod for no gain — but a function that still gives the right answer there is one that
     * cannot cause a wrong colour if that guard is ever moved.
     */
    public static int numeralColour(int depthPastCap) {
        if (depthPastCap <= 0) {
            return AeColours.VANILLA_GRAY;
        }
        if (depthPastCap >= SATURATION_DEPTH) {
            return AeColours.DANGER;
        }
        // Depth 1 is the pale end rather than a blend from gray: the first borrowed level is already this
        // mod's doing, and starting the ramp at vanilla's colour would make it look like vanilla's level.
        return AeColours.blend(AeColours.AETHERIAL, AeColours.DANGER,
                (float) (depthPastCap - 1) / (float) (SATURATION_DEPTH - 1));
    }

    /**
     * The colour of the enchantment's name.
     *
     * <p>Note what this deliberately does <em>not</em> depend on: the level. An over-cap vanilla enchantment
     * keeps vanilla's gray name and is marked only by its numeral. Category and borrowed level are separate
     * facts; neither the registry namespace nor the level can substitute for the reviewed classification.
     */
    public static int nameColour(boolean aetherialEnchantment) {
        return aetherialEnchantment ? AeColours.AETHERIAL : AeColours.VANILLA_GRAY;
    }

    /**
     * Whether this mod has anything to say about a line at all.
     *
     * <p>The guard that keeps the mixin's footprint to the lines the mod actually changes. Everything else
     * returns to vanilla untouched, which matters because {@code getFullname} is a single static method that
     * every enchantment line in the game passes through, including those of other mods.
     */
    public static boolean tints(int depthPastCap, boolean aetherialEnchantment) {
        return depthPastCap > 0 || aetherialEnchantment;
    }
}
