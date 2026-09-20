package aetherial.client;

/**
 * The colours and the geometry the integrity bar and the integrity tooltip line share.
 *
 * <p>One place, because the bar and the figure describe the same pool and a player who saw them disagree would
 * trust neither.
 *
 * <p><b>The colour is provisional.</b> Still-open question 24 asks for the aetherial colour as concrete values,
 * and when it is answered this constant is the thing that changes — it is deliberately not spelled out at the
 * two call sites. What is chosen here is a light violet, away from the green-to-red of the durability bar
 * directly above it, so that the two bars cannot be misread for one another at a glance.
 */
public final class AeIntegrityDisplay {
    /** Full ARGB, because {@code fill} takes one and a half-specified colour draws invisibly. */
    public static final int BAR_COLOUR = 0xFFB27BFF;

    /** The unfilled remainder, matching the black vanilla lays under the durability bar. */
    public static final int BAR_BACKDROP = 0xFF000000;

    /** Zero integrity, on the tooltip. A warning colour, because at zero the item is under a penalty. */
    public static final int DEPLETED_COLOUR = 0xFFD44A4A;

    /**
     * The bar's geometry inside the 16x16 item cell, taken from {@code GuiGraphicsExtractor#itemBar}: vanilla's
     * durability bar puts its two rows at {@code y + 13} and {@code y + 14}, leaving exactly one row before the
     * cell ends.
     *
     * <p><b>So this bar is one pixel tall, not two.</b> The alternative — matching vanilla's bar-plus-shadow and
     * accepting that the second row falls outside the cell onto the slot border — was rejected: the overflow
     * lands on a different background in every screen that draws a slot, and a row that changes colour with the
     * GUI behind it is worse than no shadow at all. The backdrop and the fill therefore share the single row.
     */
    public static final int BAR_LEFT_INSET = 2;
    public static final int BAR_TOP_INSET = 15;
    public static final int BAR_PIXELS = 13;

    private AeIntegrityDisplay() {}
}
