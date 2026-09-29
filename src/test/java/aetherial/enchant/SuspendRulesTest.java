package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import aetherial.enchant.SuspendRules.State;

class SuspendRulesTest {
    @Test
    void levelOneWaitsForFullDrawAndLevelTwoForHalf() {
        assertEquals(PullbackPower.FULL_DRAW_TICKS, SuspendRules.drawThreshold(1));
        assertEquals(PullbackPower.FULL_DRAW_TICKS / 2, SuspendRules.drawThreshold(2));
        assertFalse(SuspendRules.drawSuspends(1, 19));
        assertTrue(SuspendRules.drawSuspends(1, 20));
        assertFalse(SuspendRules.drawSuspends(2, 9));
        assertTrue(SuspendRules.drawSuspends(2, 10));
        assertFalse(SuspendRules.drawSuspends(0, 1000));
    }

    @Test
    void overdrawStaysFullyDrawnAndOverCapLevelsActAsTwo() {
        assertTrue(SuspendRules.drawSuspends(1, 60));
        assertTrue(SuspendRules.drawSteers(2, 60));
        assertEquals(SuspendRules.drawThreshold(2), SuspendRules.drawThreshold(5));
        assertTrue(SuspendRules.drawSteers(5, 20));
        assertFalse(SuspendRules.drawSuspends(-1, 1000));
    }

    @Test
    void airControlIsLevelTwoAtFullDrawOnly() {
        assertFalse(SuspendRules.drawSteers(2, 19));
        assertTrue(SuspendRules.drawSteers(2, 20));
        assertFalse(SuspendRules.drawSteers(1, 40));
        assertEquals(1.5F, SuspendRules.AIR_CONTROL_MULTIPLIER);
    }

    @Test
    void capLimitsOnlyDescentFasterThanTheSlowFallPace() {
        assertEquals(-0.125, SuspendRules.capFall(-0.5));
        assertEquals(-0.125, SuspendRules.capFall(-0.125));
        assertEquals(-0.1, SuspendRules.capFall(-0.1));
        assertEquals(0.42, SuspendRules.capFall(0.42));
    }

    @Test
    void levelOneStopsOnTheTickTheDrawEnds() {
        State drawn = SuspendRules.step(State.IDLE, 1, 20, true);
        assertEquals(new State(false, 0, true, false), drawn);
        assertEquals(State.IDLE, SuspendRules.step(drawn, 0, 0, true));
    }

    @Test
    void levelTwoGraceCapsExactlyTwentyTicksAfterTheDrawEnds() {
        State state = SuspendRules.step(State.IDLE, 2, 25, true);
        assertEquals(new State(true, 0, true, true), state);

        int capped = 0;
        for (int tick = 0; tick < 40; tick++) {
            state = SuspendRules.step(state, 0, 0, true);
            if (!state.capped()) {
                break;
            }
            assertFalse(state.airControl(), "the grace grants no air control");
            capped++;
        }
        assertEquals(SuspendRules.GRACE_TICKS, capped);
        assertEquals(State.IDLE, state);
    }

    @Test
    void halfDrawCapsWithoutAirControlAndStillArmsTheGrace() {
        State half = SuspendRules.step(State.IDLE, 2, 12, true);
        assertEquals(new State(true, 0, true, false), half);
        assertEquals(new State(false, SuspendRules.GRACE_TICKS - 1, true, false),
            SuspendRules.step(half, 0, 0, true));
    }

    @Test
    void landingEndsTheGraceForGood() {
        State state = SuspendRules.step(State.IDLE, 2, 20, true);
        state = SuspendRules.step(state, 0, 0, true);
        state = SuspendRules.step(state, 0, 0, true);
        assertTrue(state.capped());
        state = SuspendRules.step(state, 0, 0, false);
        assertEquals(State.IDLE, state);
        assertEquals(State.IDLE, SuspendRules.step(state, 0, 0, true));
    }

    @Test
    void aDrawEndedWhileNotSuspendingArmsNothing() {
        // Drawn on the ground (or in water, on a ladder...), loosed there, then off a ledge: an ordinary fall.
        State grounded = SuspendRules.step(State.IDLE, 2, 30, false);
        assertEquals(State.IDLE, grounded);
        assertEquals(State.IDLE, SuspendRules.step(grounded, 0, 0, true));

        // Suspending in the air, then landing while still drawn, then loosed: the last drawn tick was not
        // suspending, so the step off the edge that follows is not slowed either.
        State air = SuspendRules.step(State.IDLE, 2, 30, true);
        State landed = SuspendRules.step(air, 2, 31, false);
        assertEquals(State.IDLE, landed);
        assertEquals(State.IDLE, SuspendRules.step(landed, 0, 0, true));
    }

    @Test
    void aShortRedrawNeitherExtendsNorEndsARunningGrace() {
        State state = SuspendRules.step(State.IDLE, 2, 20, true);
        state = SuspendRules.step(state, 0, 0, true);
        int remaining = state.grace();
        state = SuspendRules.step(state, 2, 3, true);
        assertEquals(new State(false, remaining - 1, true, false), state);
    }

    @Test
    void theBodyGatesTheDrawEvenMidDraw() {
        assertEquals(State.IDLE, SuspendRules.step(State.IDLE, 1, 40, false));
        State air = SuspendRules.step(State.IDLE, 2, 20, true);
        assertTrue(air.airControl());
        assertEquals(State.IDLE, SuspendRules.step(air, 2, 21, false));
    }

    @Test
    void impossibleStatesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new State(false, -1, true, false));
        assertThrows(IllegalArgumentException.class, () -> new State(false, SuspendRules.GRACE_TICKS, true, false));
        assertThrows(IllegalArgumentException.class, () -> new State(true, 3, true, false));
        assertThrows(IllegalArgumentException.class, () -> new State(false, 3, false, false));
        assertThrows(IllegalArgumentException.class, () -> new State(false, 0, false, true));
    }
}
