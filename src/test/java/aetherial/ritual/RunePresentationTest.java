package aetherial.ritual;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RunePresentationTest {
    @Test void runeMovesContinuouslyIntoSuccessfulInfusionAndVanishesOnlyAtItsEnd() {
        var timing = RitualTiming.CORE;
        var work = RunePresentation.orbit(timing.workTicks(), -1, timing, false);
        assertEquals(work, RunePresentation.orbit(timing.workTicks(), 0, timing, true));
        double previous = Math.hypot(work.x(), work.z());
        for (int tick = 1; tick < timing.infusionTicks(); tick++) {
            var pose = RunePresentation.orbit(timing.workTicks(), tick, timing, true);
            double radius = Math.hypot(pose.x(), pose.z());
            assertTrue(radius < previous && radius > 0 && pose.scale() > 0);
            previous = radius;
        }
        assertEquals(new RunePresentation.Orbit(0, 0, 0, 0),
            RunePresentation.orbit(timing.workTicks(), timing.infusionTicks(), timing, true));
    }

    @Test void interruptedCarrierReturnsWholeRatherThanBeingConsumed() {
        var timing = RitualTiming.CORE;
        var work = RunePresentation.orbit(9, -1, timing, false);
        assertEquals(work, RunePresentation.orbit(9, 0, timing, false));
        var returned = RunePresentation.orbit(9, timing.returnTicks(), timing, false);
        assertEquals(.45, returned.x(), 1e-9);
        assertEquals(-.12, returned.y(), 1e-9);
        assertEquals(0, returned.z(), 1e-9);
        assertEquals(1, returned.scale());
    }
}
