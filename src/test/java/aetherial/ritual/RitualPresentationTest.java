package aetherial.ritual;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RitualPresentationTest {
    @Test
    void workRisesEarlyAndHoldsEnoughSpaceForParticles() {
        for (var timing : RitualTiming.values()) {
            int duration = timing.workTicks();
            assertEquals(RitualPresentation.idle(100, 0), RitualPresentation.work(100, 0, duration, 0, 0));
            assertEquals(1, RitualPresentation.workLift(duration * .5, duration, 0), 1e-10);
            assertTrue(RitualPresentation.work(100, duration * .5, duration, 0, 0).height() > 2.15);
        }
    }

    @Test
    void everyConclusionKeepsHeightAndRotationContinuousThenReturnsSmoothly() {
        for (var timing : RitualTiming.values()) {
            int duration = timing.workTicks();
            for (double worked : new double[]{10, duration * .5, duration}) {
                for (boolean success : new boolean[]{false, true}) {
                    double offset = .8;
                    double resolved = 100 + worked;
                    double endOffset = offset + RitualPresentation.workSpin(worked, duration);
                    var before = RitualPresentation.work(resolved, worked, duration, 0, offset);
                    var after = RitualPresentation.ending(resolved, 0, worked, duration, 0, success, endOffset, timing);
                    assertEquals(before, after, "server conclusion must not reset pose");
                    double previous = before.height();
                    for (double elapsed = .25; elapsed <= timing.endingTicks(); elapsed += .25) {
                        var pose = RitualPresentation.ending(resolved + elapsed, elapsed, worked, duration, 0,
                            success, endOffset, timing);
                        assertTrue(Math.abs(pose.height() - previous) < .03, "descent stepped instead of easing");
                        previous = pose.height();
                    }
                    double finalOffset = endOffset + RitualPresentation.endingSpin(timing.endingTicks(),
                        worked, duration, timing);
                    assertEquals(RitualPresentation.idle(resolved + timing.endingTicks(), finalOffset),
                        RitualPresentation.ending(resolved + timing.endingTicks(),
                            timing.endingTicks(), worked, duration, 0, success, endOffset, timing));
                }
            }
        }
    }

    @Test
    void successHoldsForInfusionAndSealBeforeDescending() {
        for (var timing : RitualTiming.values()) {
            int hold = timing.infusionTicks() + timing.sealTicks();
            assertEquals(1, RitualPresentation.endingLift(hold, 80, 80, 0, true, timing));
            assertEquals(.5, RitualPresentation.endingLift(hold + timing.returnTicks() / 2.0, 80, 80, 0, true, timing));
            assertEquals(0, RitualPresentation.endingLift(timing.endingTicks(), 80, 80, 0, true, timing));
            assertTrue(RitualPresentation.endingLift(hold, 80, 80, 0, false, timing) < .2,
                "failed work should return without holding a successful infusion pose");
        }
    }

    @Test
    void startingAnotherRitualDuringReturnPreservesItsCurrentPose() {
        for (var timing : RitualTiming.values()) {
            double elapsed = timing.infusionTicks() + timing.sealTicks() + timing.returnTicks() * .35;
            double lift = RitualPresentation.endingLift(elapsed, 80, 80, 0, true, timing);
            double rotation = 2.4 + RitualPresentation.endingSpin(elapsed, 80, 80, timing);
            assertEquals(RitualPresentation.ending(200, elapsed, 80, 80, 0, true, 2.4, timing),
                RitualPresentation.work(200, 0, 60, lift, rotation));
        }
    }
}
