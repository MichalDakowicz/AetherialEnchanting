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
    @DisplayName("blackout lasts exactly three seconds")
    void blackoutWindow() {
        long hitTime = 12_345L;
        long expiry = VisionSight.blackoutExpiry(hitTime);

        assertEquals(hitTime + 60L, expiry);
        assertTrue(VisionSight.blackoutActive(expiry, hitTime));
        assertTrue(VisionSight.blackoutActive(expiry, expiry - 1L));
        assertFalse(VisionSight.blackoutActive(expiry, expiry));
        assertFalse(VisionSight.blackoutActive(expiry, expiry + 1L));
        assertFalse(VisionSight.blackoutActive(expiry + 61L, hitTime));
    }
}
