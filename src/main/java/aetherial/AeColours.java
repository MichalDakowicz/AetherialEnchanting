package aetherial;

/**
 * The mod's palette, in one place because <b>the mod's colour is one decision</b> with more than one surface to
 * land on. Still-open question 24, now settled: these are the values, chosen after looking at them in a client.
 *
 * <p>Before this existed the aetherial violet was written out at the integrity bar and would have been written
 * out again at the tooltip numeral. Two copies of one colour is the shape of a bug rather than a duplication
 * worth tolerating: one of them gets retuned and the other is found months later by a player asking why the bar
 * and the numeral disagree about what this mod's colour is. Settling 24 does not retire that argument — it is
 * the reason a future retune stays a one-file change.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, and deliberately <b>not</b> under {@code client/} —
 * {@code Enchantment.getFullname} is called from {@code EnchantCommand} as well as from the tooltip, so the
 * code that tints it runs on a dedicated server too and must not drag a client-only class onto that classpath.
 *
 * <p><b>Values here are RGB, without alpha.</b> That is the form chat styling takes ({@code Style.withColor}
 * reads a plain RGB int), while the GUI's {@code fill} wants ARGB and draws invisibly when handed a
 * half-specified colour. Storing the unambiguous half and widening at the one call site that needs it is why
 * {@link #opaque} exists rather than a second set of constants.
 */
public final class AeColours {
    /**
     * The aetherial colour: a light violet, and the mod's own signature.
     *
     * <p>Chosen to sit away from the green-to-red of vanilla's durability bar, so the integrity bar drawn
     * directly beneath that one cannot be misread for it at a glance, and confirmed legible as tooltip text
     * against the dark background before being settled.
     */
    public static final int AETHERIAL = 0xB27BFF;

    /**
     * Danger: a spent pool, and the far end of the over-cap numeral ramp.
     *
     * <p>One constant for both, because they are the same statement — this item is being pushed past what it
     * can hold — and a player shown two different reds would reasonably assume they meant two different things.
     * Deliberately not vanilla's {@code ChatFormatting.RED}, which {@code getFullname} already spends on
     * curses; a curse is a different warning and has to stay distinguishable from this one.
     */
    public static final int DANGER = 0xD44A4A;

    /**
     * What vanilla tints an ordinary enchantment line, as a literal rather than a reference to
     * {@code ChatFormatting.GRAY}.
     *
     * <p>A literal because this class stays game-free, and the value is not ours to drift from: it is here so
     * the tint code has something to return for "leave it looking exactly as vanilla would", and it must keep
     * matching {@code ChatFormatting.GRAY} rather than becoming a shade of our own.
     */
    public static final int VANILLA_GRAY = 0xAAAAAA;

    private AeColours() {}

    /** The same colour as ARGB, fully opaque, for the GUI calls that draw nothing without an alpha channel. */
    public static int opaque(int rgb) {
        return 0xFF000000 | rgb;
    }

    /**
     * Blends between two RGB colours, channel by channel, at {@code t} in {@code [0, 1]}.
     *
     * <p>A straight sRGB blend rather than a perceptual one. The ramp it serves is three stops wide and runs
     * violet to red, which passes through magenta rather than through the grey that makes naive blending look
     * muddy — so the cost of the simple version is not visible here, and a colour-space conversion would be
     * machinery this mod would own forever for one gradient.
     */
    public static int blend(int from, int to, float t) {
        float amount = Float.isNaN(t) ? 0.0F : Math.clamp(t, 0.0F, 1.0F);
        int red = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * amount);
        int green = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * amount);
        int blue = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * amount);
        return (red << 16) | (green << 8) | blue;
    }
}
