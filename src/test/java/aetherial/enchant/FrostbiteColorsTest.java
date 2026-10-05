package aetherial.enchant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FrostbiteColorsTest {
    @Test
    void coldColorBuildsWithTheCombatClockThenClears() {
        var visual = new FrostbiteVisual(100, 160, 0);
        assertEquals(0xFFFFFFFF, FrostbiteColors.tint(0xFFFFFFFF, visual.coverage(100)));
        int first = FrostbiteColors.tint(0xFFFFFFFF, visual.coverage(110));
        int later = FrostbiteColors.tint(0xFFFFFFFF, visual.coverage(120));
        assertTrue(((first >>> 16) & 255) > ((later >>> 16) & 255));
        assertTrue(((first >>> 8) & 255) > ((later >>> 8) & 255));
        assertEquals(255, later & 255);
        assertEquals(0xFF8FCCFF, FrostbiteColors.tint(0xFFFFFFFF,
            new FrostbiteVisual(100, 160, 140).coverage(120)));
        assertEquals(0xFFFFFFFF, FrostbiteColors.tint(0xFFFFFFFF, visual.coverage(160)));
    }

    @Test
    void preservesNativeAlphaAndComposesWithOriginalDyeColor() {
        assertEquals(0x408FCCFF, FrostbiteColors.tint(0x40FFFFFF, 1.0F));
        assertEquals(0x7F486680, FrostbiteColors.tint(0x7F808080, 1.0F));
        assertEquals(0xFF8FCCFF, FrostbiteColors.tint(0xFFFFFFFF, 10.0F));
        assertEquals(0x40808080, FrostbiteColors.tint(0x40808080, Float.NaN));
        assertEquals(0x40808080, FrostbiteColors.tint(0x40808080, -1.0F));
    }
}
