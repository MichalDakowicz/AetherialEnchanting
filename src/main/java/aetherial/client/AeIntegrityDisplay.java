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

    /**
     * Zero integrity, on both surfaces: the whole bar and the tooltip figure. One constant rather than two,
     * because the bar and the tooltip are describing the same state and a player who saw two different reds
     * would reasonably assume they meant two different things.
     */
    public static final int DEPLETED_COLOUR = 0xFFD44A4A;

    /**
     * The bar's geometry inside the 16x16 item cell, taken from {@code GuiGraphicsExtractor#itemBar}: vanilla's
     * durability bar fills rows {@code y + 13} and {@code y + 14} with black, then draws its coloured row over
     * the first of the two. <b>Row {@code y + 14} is therefore only a shadow</b> — 13 pixels wide, at the same
     * left inset, and carrying no information.
     *
     * <p><b>This bar takes that row, rather than the free row below it.</b> Sitting at {@code y + 15} was the
     * first attempt and read as detached — a stray line near the bottom edge of the cell rather than a second
     * bar belonging to the first. Overdrawing the shadow costs nothing, because our fill covers it exactly:
     * same width, same inset, one row. The two bars now touch, which is what makes them read as a pair.
     *
     * <p>One pixel tall, not two, and that part is forced: a two-row bar starting here would run to
     * {@code y + 16}, outside the cell and onto the slot border — a different colour in every screen that draws
     * a slot. The backdrop and the fill share the single row instead.
     */
    public static final int BAR_LEFT_INSET = 2;
    public static final int BAR_TOP_INSET = 14;
    public static final int BAR_PIXELS = 13;

    private AeIntegrityDisplay() {}
}
