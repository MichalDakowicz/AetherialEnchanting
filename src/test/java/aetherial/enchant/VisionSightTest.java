package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VisionSightTest {
    @Test
    @DisplayName("dark vision begins at level II")
    void darkVisionLevel() {
        assertFalse(VisionSight.hasDarkVision(0));
        assertFalse(VisionSight.hasDarkVision(1));
        assertTrue(VisionSight.hasDarkVision(2));
        assertTrue(VisionSight.hasDarkVision(3));
    }

    @Test
    @DisplayName("underwater fog extends the vanilla far plane by thirty-five percent")
    void underwaterFogExtension() {
        assertEquals(135.0F, VisionSight.underwaterFarPlane(100.0F, 500.0F), 0.0001F);
    }

    @Test
    @DisplayName("underwater fog never passes the render-distance cap")
    void underwaterFogCap() {
        assertEquals(120.0F, VisionSight.underwaterFarPlane(100.0F, 120.0F), 0.0001F);
        assertEquals(150.0F, VisionSight.underwaterFarPlane(200.0F, 150.0F), 0.0001F);
    }

    @Test
    @DisplayName("dark vision preserves a stronger vanilla night-vision blend")
    void darkVisionPreservesStrongerVanillaLighting() {
        assertEquals(0.4F, VisionSight.darkVisionIntensity(0.1F), 0.0001F);
        assertEquals(0.8F, VisionSight.darkVisionIntensity(0.8F), 0.0001F);
    }

    @Test
    @DisplayName("blackout lasts exactly one and a half seconds")
    void blackoutWindow() {
        long hitTime = 12_345L;
        long expiry = VisionSight.blackoutExpiry(hitTime);

        assertEquals(hitTime + 30L, expiry);
        assertTrue(VisionSight.blackoutActive(expiry, hitTime));
        assertTrue(VisionSight.blackoutActive(expiry, expiry - 1L));
        assertFalse(VisionSight.blackoutActive(expiry, expiry));
        assertFalse(VisionSight.blackoutActive(expiry, expiry + 1L));
        assertFalse(VisionSight.blackoutActive(expiry + 31L, hitTime));
    }
}
