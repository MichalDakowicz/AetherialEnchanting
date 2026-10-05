package aetherial.enchant;

/** Game-free native overlay palette: blend blue into texture RGB without changing its transparency. */
public final class FrostbiteColors {
    public static final int ICE_RGB = 0x55AAFF;
    public static final float MAX_BLEND = 0.85F;
    public static final int FIRST_ROW = 16;
    public static final int HURT_ROW = 17;
    public static final int ATLAS_HEIGHT = 33;
    private static final int NATIVE_WHITE_ROW = 10;
    private static final int NATIVE_HURT_ROW = 3;

    private FrostbiteColors() {}

    public static int coordinates(int original, float coverage) {
        if (!Float.isFinite(coverage) || coverage <= 0.0F) return original;
        int step = Math.round(Math.min(1.0F, coverage) * 15.0F);
        if (step == 0) return original;
        int row = original >>> 16;
        int column = original & 0xFFFF;
        if (column > 15) return original;
        if (row == NATIVE_HURT_ROW) return step | HURT_ROW << 16;
        if (row != NATIVE_WHITE_ROW) return original;
        return step | (column == 0 ? FIRST_ROW : HURT_ROW + column) << 16;
    }

    public static int pixel(int step, int row) {
        if (step < 0 || step > 15 || row < FIRST_ROW || row >= ATLAS_HEIGHT) {
            throw new IllegalArgumentException("Outside Frostbite overlay palette");
        }
        int nativeColor = row == FIRST_ROW ? 0xFFFFFFFF : row == HURT_ROW ? 0xB2FF0000
            : ((int) ((1.0F - (row - HURT_ROW) / 15.0F * 0.75F) * 255.0F) << 24) | 0xFFFFFF;
        if (step == 0) return nativeColor;
        double frost = step / 15.0 * MAX_BLEND;
        double nativeAlpha = (nativeColor >>> 24) / 255.0;
        double remaining = nativeAlpha * (1.0 - frost);
        int result = (int) Math.round(remaining * 255.0) << 24;
        for (int shift = 0; shift <= 16; shift += 8) {
            int ice = (ICE_RGB >>> shift) & 255;
            int nativeChannel = (nativeColor >>> shift) & 255;
            // entity.fsh mixes overlay RGB into the sampled texture. Compose the existing hurt/flash blend
            // with frost into one palette texel; multiplying vertex color could only darken colored skins.
            double mixed = (ice * frost + nativeChannel * (1.0 - nativeAlpha) * (1.0 - frost))
                / (1.0 - remaining);
            result |= (int) Math.round(mixed) << shift;
        }
        return result;
    }
}
