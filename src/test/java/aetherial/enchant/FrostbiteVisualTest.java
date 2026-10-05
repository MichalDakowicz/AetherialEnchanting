package aetherial.enchant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FrostbiteVisualTest {
    @Test
    void slowBuildsGraduallyAndExpiresWhileFreezeIsFullyTinted() {
        var slow = new FrostbiteVisual(100, 160, 0);
        assertEquals(0.0F, slow.coverage(100));
        assertTrue(slow.coverage(110) > 0.0F && slow.coverage(110) < slow.coverage(120));
        assertEquals(0.85F, slow.coverage(140));
        assertEquals(0.0F, slow.coverage(160));
        assertEquals(1.0F, new FrostbiteVisual(100, 160, 140).coverage(120));
        assertEquals(0.85F, new FrostbiteVisual(100, 160, 140).coverage(140));
        assertEquals(0.0F, FrostbiteVisual.EMPTY.coverage(100));
    }
}
