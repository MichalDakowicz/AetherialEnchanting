package aetherial.enchant;

/** Game-free color multiplier: texture detail and native dye/transparency survive the frost tint. */
public final class FrostbiteColors {
    public static final int ICE_RGB = 0x8FCCFF;

    private FrostbiteColors() {}

    public static int tint(int original, float coverage) {
        if (!Float.isFinite(coverage) || coverage <= 0.0F) return original;
        float strength = Math.min(1.0F, coverage);
        int result = original & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int source = (original >>> shift) & 255;
            int ice = (ICE_RGB >>> shift) & 255;
            float multiplier = 255.0F + (ice - 255.0F) * strength;
            result |= Math.round(source * multiplier / 255.0F) << shift;
        }
        return result;
    }
}
