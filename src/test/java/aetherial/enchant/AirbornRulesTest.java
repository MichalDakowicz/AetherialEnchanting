package aetherial.enchant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AirbornRulesTest {
    @Test
    void budgetsAreOverCapAndCannotRechargeByReleasingCrouchOrChangingGear() {
        assertEquals(0, AirbornRules.duration(1));
        assertEquals(40, AirbornRules.duration(2));
        assertEquals(80, AirbornRules.duration(3));
        assertEquals(120, AirbornRules.duration(4));
        var first = AirbornRules.step(AirbornRules.State.IDLE, 3, 100, false, true, true);
        assertTrue(first.hovering(179));
        assertFalse(first.hovering(180));
        var released = AirbornRules.step(first, 0, 101, false, true, false);
        var retried = AirbornRules.step(released, 4, 102, false, true, true);
        assertTrue(retried.used());
        assertFalse(retried.hovering(102));
        var landed = AirbornRules.step(retried, 4, 103, true, true, false);
        assertTrue(AirbornRules.step(landed, 4, 104, false, true, true).hovering(104));
    }

    @Test
    void holdingCrouchBeforeTakeoffDoesNotActivateAndFluidsEndHover() {
        var grounded = AirbornRules.step(AirbornRules.State.IDLE, 4, 0, true, true, true);
        assertFalse(AirbornRules.step(grounded, 4, 1, false, true, true).hovering(1));
        var hover = AirbornRules.step(AirbornRules.State.IDLE, 4, 1, false, true, true);
        assertFalse(AirbornRules.step(hover, 4, 2, false, false, true).hovering(2));
    }
}
