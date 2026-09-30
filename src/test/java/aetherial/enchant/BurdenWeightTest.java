package aetherial.enchant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BurdenWeightTest {
    @Test void rampCapsAndResetIsImmediate() {
        assertEquals(0.0, BurdenWeight.penalty(0));
        assertEquals(0.30, BurdenWeight.penalty(300), 1e-12);
        assertEquals(0.60, BurdenWeight.penalty(600), 1e-12);
        assertEquals(0.60, BurdenWeight.penalty(Integer.MAX_VALUE), 1e-12);
        assertEquals(600, BurdenWeight.next(Integer.MAX_VALUE, true));
        assertEquals(0, BurdenWeight.next(600, false));
        assertEquals(1, BurdenWeight.next(0, true));
    }

    @Test void loweredJumpTargetsHeightRatherThanVelocity() {
        for (double launch : new double[] {0.42F, 0.62F, 0.1}) {
            double normal = BurdenWeight.jumpHeight(launch, 0.08, 0.98F);
            for (double penalty : new double[] {0.0, 0.25, 0.5}) {
                double lowered = BurdenWeight.jumpVelocity(launch, penalty, 0.08, 0.98F);
                assertEquals(normal * (1.0 - penalty), BurdenWeight.jumpHeight(lowered, 0.08, 0.98F), 1e-10);
            }
        }
        assertEquals(0.21, BurdenWeight.jumpVelocity(0.42, 0.5, 0.0, 0.98), 1e-12);
    }
}
