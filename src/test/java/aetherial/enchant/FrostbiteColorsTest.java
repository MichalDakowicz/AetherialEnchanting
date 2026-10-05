package aetherial.enchant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FrostbiteColorsTest {
    private static final int NO_OVERLAY = 10 << 16;

    @Test
    void blendsVisibleBlueIntoColoredSkinsDuringSlowAndFreezeWithoutChangingAlpha() {
        int[] skins = {0xFF387938, 0xFF16120D, 0xFFF29CAA, 0xFF734734, 0xFFECE327, 0x40FFFFFF};
        for (int skin : skins) {
            int slow = shade(skin, NO_OVERLAY, 0.85F);
            int frozen = shade(skin, NO_OVERLAY, 1.0F);
            assertTrue(blue(slow) > green(slow) && blue(slow) > red(slow),
                () -> "Colored skin did not become blue: " + Integer.toHexString(skin));
            assertTrue(blue(frozen) - red(frozen) > blue(slow) - red(slow));
            assertEquals(skin >>> 24, slow >>> 24);
            assertEquals(skin >>> 24, frozen >>> 24);
            assertNotEquals(FrostbiteColors.ICE_RGB, frozen & 0xFFFFFF, "Native texture detail was erased");
        }
        assertNotEquals(shade(0xFF387938, NO_OVERLAY, 1.0F), shade(0xFF16120D, NO_OVERLAY, 1.0F));
    }

    @Test
    void combatClockSelectsIncreasingBlueStrengthThenRestoresNativeOverlay() {
        var visual = new FrostbiteVisual(100, 160, 0);
        assertEquals(NO_OVERLAY, FrostbiteColors.coordinates(NO_OVERLAY, visual.coverage(100)));
        int first = FrostbiteColors.coordinates(NO_OVERLAY, visual.coverage(110));
        int later = FrostbiteColors.coordinates(NO_OVERLAY, visual.coverage(120));
        assertEquals(FrostbiteColors.FIRST_ROW, first >>> 16);
        assertTrue((first & 0xFFFF) < (later & 0xFFFF));
        assertTrue((palette(first) >>> 24) > (palette(later) >>> 24));
        assertEquals(15 | FrostbiteColors.FIRST_ROW << 16,
            FrostbiteColors.coordinates(NO_OVERLAY, new FrostbiteVisual(100, 160, 140).coverage(120)));
        assertEquals(NO_OVERLAY, FrostbiteColors.coordinates(NO_OVERLAY, visual.coverage(160)));
    }

    @Test
    void frostComposesWithHurtAndWhiteFlashInsteadOfHidingBehindRepeatedHits() {
        int greenSkin = 0xFF387938;
        int normal = shade(greenSkin, NO_OVERLAY, 0.85F);
        int hurt = shade(greenSkin, 3 << 16, 0.85F);
        assertTrue(blue(hurt) > red(hurt) && blue(hurt) > green(hurt));
        assertTrue(red(hurt) > red(normal), "Native hurt cue disappeared");
        assertEquals(FrostbiteColors.HURT_ROW, FrostbiteColors.coordinates(3 << 16, 0.85F) >>> 16);
        for (int flash = 1; flash <= 15; flash++) {
            int original = flash | 10 << 16;
            int coordinates = FrostbiteColors.coordinates(original, 0.85F);
            assertEquals(FrostbiteColors.HURT_ROW + flash, coordinates >>> 16);
            int color = shade(greenSkin, original, 0.85F);
            assertTrue(blue(color) > red(color) && blue(color) > green(color));
            assertTrue(red(color) >= red(normal), "Native white flash was suppressed");
        }
        assertEquals(0xB2FF0000, FrostbiteColors.pixel(0, FrostbiteColors.HURT_ROW));
        assertEquals(0x3FFFFFFF, FrostbiteColors.pixel(0, FrostbiteColors.ATLAS_HEIGHT - 1));
    }

    @Test
    void paletteBoundsAndInvalidCoveragePreserveNativeCoordinates() {
        for (int row = FrostbiteColors.FIRST_ROW; row < FrostbiteColors.ATLAS_HEIGHT; row++) {
            int previousAlpha = 256;
            for (int step = 0; step <= 15; step++) {
                int alpha = FrostbiteColors.pixel(step, row) >>> 24;
                assertTrue(alpha <= previousAlpha);
                previousAlpha = alpha;
            }
        }
        for (float coverage : new float[]{Float.NaN, Float.POSITIVE_INFINITY, -1.0F, 0.0F}) {
            assertEquals(NO_OVERLAY, FrostbiteColors.coordinates(NO_OVERLAY, coverage));
        }
        assertEquals(FrostbiteColors.coordinates(NO_OVERLAY, 1.0F),
            FrostbiteColors.coordinates(NO_OVERLAY, 10.0F));
        assertEquals(6 << 16, FrostbiteColors.coordinates(6 << 16, 1.0F));
        assertThrows(IllegalArgumentException.class, () -> FrostbiteColors.pixel(16, FrostbiteColors.FIRST_ROW));
        assertThrows(IllegalArgumentException.class, () -> FrostbiteColors.pixel(0, 15));
    }

    private static int palette(int coordinates) {
        return FrostbiteColors.pixel(coordinates & 0xFFFF, coordinates >>> 16);
    }

    private static int shade(int skin, int originalOverlay, float coverage) {
        int overlay = palette(FrostbiteColors.coordinates(originalOverlay, coverage));
        // Pinned entity.fsh: color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a).
        // Alpha deliberately remains the sampled texture's alpha, including translucent model shells.
        double remaining = (overlay >>> 24) / 255.0;
        int result = skin & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int source = (skin >>> shift) & 255;
            int frost = (overlay >>> shift) & 255;
            result |= (int) Math.round(frost * (1.0 - remaining) + source * remaining) << shift;
        }
        return result;
    }

    private static int red(int color) { return (color >>> 16) & 255; }
    private static int green(int color) { return (color >>> 8) & 255; }
    private static int blue(int color) { return color & 255; }
}
