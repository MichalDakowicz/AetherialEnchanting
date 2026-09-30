package aetherial.enchant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BurdenWeightTest {
    @Test void rampCapsAndResetIsImmediate() {
        assertEquals(0.0, BurdenWeight.penalty(0));
        assertEquals(0.15, BurdenWeight.penalty(600), 1e-12);
        assertEquals(0.30, BurdenWeight.penalty(1200), 1e-12);
        assertEquals(0.30, BurdenWeight.penalty(Integer.MAX_VALUE), 1e-12);
        assertEquals(1200, BurdenWeight.next(Integer.MAX_VALUE, true));
        assertEquals(0, BurdenWeight.next(1200, false));
        assertEquals(1, BurdenWeight.next(0, true));
    }
}
