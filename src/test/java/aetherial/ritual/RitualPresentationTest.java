package aetherial.ritual;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RitualPresentationTest {
    @Test
    void workRisesEarlyAndHoldsEnoughSpaceForParticles() {
        for (var kind : RitualKind.values()) {
            int duration = kind.durationTicks();
            assertEquals(RitualPresentation.idle(100, 0), RitualPresentation.work(100, 0, duration, 0, 0));
            assertEquals(1, RitualPresentation.workLift(duration * .5, duration, 0), 1e-10);
            assertTrue(RitualPresentation.work(100, duration * .5, duration, 0, 0).height() > 2.15);
        }
    }

    @Test
    void everyConclusionKeepsHeightAndRotationContinuousThenReturnsSmoothly() {
        for (var kind : RitualKind.values()) {
            int duration = kind.durationTicks();
            for (double worked : new double[]{10, duration * .5, duration}) {
                for (boolean success : new boolean[]{false, true}) {
                    double offset = .8;
                    double resolved = 100 + worked;
                    double endOffset = offset + RitualPresentation.workSpin(worked, duration);
                    var before = RitualPresentation.work(resolved, worked, duration, 0, offset);
                    var after = RitualPresentation.ending(resolved, 0, worked, duration, 0, success, endOffset);
                    assertEquals(before, after, "server conclusion must not reset pose");
                    double previous = before.height();
                    for (double elapsed = .25; elapsed <= RitualPresentation.ENDING_TICKS; elapsed += .25) {
                        var pose = RitualPresentation.ending(resolved + elapsed, elapsed, worked, duration, 0,
                            success, endOffset);
                        assertTrue(Math.abs(pose.height() - previous) < .02, "descent stepped instead of easing");
                        previous = pose.height();
                    }
                    double finalOffset = endOffset + RitualPresentation.endingSpin(RitualPresentation.ENDING_TICKS,
                        worked, duration);
                    assertEquals(RitualPresentation.idle(resolved + RitualPresentation.ENDING_TICKS, finalOffset),
                        RitualPresentation.ending(resolved + RitualPresentation.ENDING_TICKS,
                            RitualPresentation.ENDING_TICKS, worked, duration, 0, success, endOffset));
                }
            }
        }
    }

    @Test
    void successHoldsForInfusionAndSealBeforeDescending() {
        int hold = RitualPresentation.INFUSION_TICKS + RitualPresentation.SEAL_TICKS;
        assertEquals(1, RitualPresentation.endingLift(hold, 80, 80, 0, true));
        assertEquals(.5, RitualPresentation.endingLift(hold + RitualPresentation.RETURN_TICKS / 2.0, 80, 80, 0, true));
        assertEquals(0, RitualPresentation.endingLift(RitualPresentation.ENDING_TICKS, 80, 80, 0, true));
        assertTrue(RitualPresentation.endingLift(hold, 80, 80, 0, false) < .2,
            "failed work should return without holding a successful infusion pose");
    }

    @Test
    void startingAnotherRitualDuringReturnPreservesItsCurrentPose() {
        double elapsed = 35;
        double lift = RitualPresentation.endingLift(elapsed, 80, 80, 0, true);
        double rotation = 2.4 + RitualPresentation.endingSpin(elapsed, 80, 80);
        assertEquals(RitualPresentation.ending(200, elapsed, 80, 80, 0, true, 2.4),
            RitualPresentation.work(200, 0, 60, lift, rotation));
    }
}
