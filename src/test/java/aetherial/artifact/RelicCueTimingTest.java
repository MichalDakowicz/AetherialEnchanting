package aetherial.artifact;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RelicCueTimingTest {
    @Test
    void approachChimesTwiceOnceThenWaitsForExitAndCooldown() {
        assertTrue(RelicCueTiming.startDoubleChime(true, false, false, 100, 0));
        assertFalse(RelicCueTiming.startDoubleChime(true, true, false, 101, 0));
        assertFalse(RelicCueTiming.startDoubleChime(true, false, false, 101, 100 + RelicCueTiming.APPROACH_COOLDOWN));
        assertTrue(RelicCueTiming.playSecondNote(false, 105, 105));
        assertFalse(RelicCueTiming.playSecondNote(false, 104, 105));
        assertFalse(RelicCueTiming.playSecondNote(true, 105, 105));
        assertFalse(RelicCueTiming.startDoubleChime(true, false, true, 1000, 0));
    }
}
