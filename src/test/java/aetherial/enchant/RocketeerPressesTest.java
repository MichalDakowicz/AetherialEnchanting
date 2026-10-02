package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RocketeerPressesTest {
    @Test
    void twoInputEdgesWorkWithoutPhysicalMovement() {
        var first = RocketeerPresses.step(RocketeerPresses.State.IDLE, 100, false, true);
        assertFalse(first.doublePress());
        var second = RocketeerPresses.step(first.state(), 100, false, true);
        assertTrue(second.doublePress());
        assertEquals(RocketeerPresses.State.IDLE, second.state());
    }

    @Test
    void heldAndReleasedKeysNeverCountAsAnotherPress() {
        var first = RocketeerPresses.step(RocketeerPresses.State.IDLE, 100, false, true);
        assertFalse(RocketeerPresses.step(first.state(), 101, true, true).doublePress());
        assertFalse(RocketeerPresses.step(first.state(), 102, true, false).doublePress());
        assertFalse(RocketeerPresses.step(first.state(), 102, false, false).doublePress());
        assertEquals(first.state(), RocketeerPresses.step(first.state(), 101, true, true).state());
    }

    @Test
    void pairExpiresAfterSevenTicksAndLatePressStartsNewPair() {
        var first = RocketeerPresses.step(RocketeerPresses.State.IDLE, 100, false, true);
        assertTrue(RocketeerPresses.step(first.state(), 107, false, true).doublePress());
        var late = RocketeerPresses.step(first.state(), 108, false, true);
        assertFalse(late.doublePress());
        assertTrue(RocketeerPresses.step(late.state(), 109, false, true).doublePress());
    }

    @Test
    void consumedPairCannotTriggerAnotherLaunchOnThirdPress() {
        var first = RocketeerPresses.step(RocketeerPresses.State.IDLE, 100, false, true);
        var second = RocketeerPresses.step(first.state(), 101, false, true);
        assertFalse(RocketeerPresses.step(second.state(), 102, false, true).doublePress());
    }

    @Test
    void clockRewindCannotPairWithOldPress() {
        var first = RocketeerPresses.step(RocketeerPresses.State.IDLE, 100, false, true);
        assertFalse(RocketeerPresses.step(first.state(), 99, false, true).doublePress());
    }
}
