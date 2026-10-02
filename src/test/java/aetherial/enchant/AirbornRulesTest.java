package aetherial.enchant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AirbornRulesTest {
    @Test
    void budgetsAreOverCapAndReleaseStartsFiveSecondRecharge() {
        assertEquals(0, AirbornRules.duration(1));
        assertEquals(40, AirbornRules.duration(2));
        assertEquals(80, AirbornRules.duration(3));
        assertEquals(120, AirbornRules.duration(4));
        var first = AirbornRules.step(AirbornRules.State.IDLE, 3, 100, false, true, true);
        assertTrue(first.hovering(179));
        assertFalse(first.hovering(180));
        var released = AirbornRules.step(first, 3, 101, false, true, false);
        assertEquals(201, released.readyAt());
        var retried = AirbornRules.step(released, 4, 102, false, true, true);
        assertFalse(retried.hovering(102));
        var landed = AirbornRules.step(retried, 4, 103, true, true, false);
        assertEquals(201, landed.readyAt());
        assertFalse(AirbornRules.step(landed, 4, 200, false, true, true).hovering(200));
        assertTrue(AirbornRules.step(landed, 4, 201, false, true, true).hovering(201));
    }

    @Test
    void holdingCrouchBeforeTakeoffDoesNotActivateAndFluidsEndHover() {
        var grounded = AirbornRules.step(AirbornRules.State.IDLE, 4, 0, true, true, true);
        assertFalse(AirbornRules.step(grounded, 4, 1, false, true, true).hovering(1));
        var hover = AirbornRules.step(AirbornRules.State.IDLE, 4, 1, false, true, true);
        assertFalse(AirbornRules.step(hover, 4, 2, false, false, true).hovering(2));
        assertEquals(102, AirbornRules.step(hover, 4, 2, false, false, true).readyAt());
    }

    @Test
    void expiryStartsCooldownAtExpiryAndStillNeedsFreshCrouch() {
        var hover = AirbornRules.step(AirbornRules.State.IDLE, 2, 100, false, true, true);
        var late = AirbornRules.step(hover, 2, 230, false, true, false);
        assertEquals(240, late.readyAt());
        assertFalse(AirbornRules.step(late, 2, 239, false, true, true).hovering(239));
        var held = AirbornRules.step(late, 2, 239, false, true, true);
        assertFalse(AirbornRules.step(held, 2, 240, false, true, true).hovering(240));
        var release = AirbornRules.step(held, 2, 240, false, true, false);
        assertTrue(AirbornRules.step(release, 2, 240, false, true, true).hovering(240));
    }

    @Test
    void landingAndGearRemovalEndHoverWithoutRefillingItAndMarkedHoverStartsThenEndsEarly() {
        var hover = AirbornRules.step(AirbornRules.State.IDLE, 4, 100, false, true, true);
        assertEquals(201, AirbornRules.step(hover, 4, 101, true, true, true).readyAt());
        assertEquals(201, AirbornRules.step(hover, 0, 101, false, true, true).readyAt());
        var marked = AirbornRules.backlashed(hover, 100);
        assertTrue(marked.hovering(100));
        assertTrue(marked.unsafeExit());
        assertEquals(160, marked.until());
        assertEquals(260, AirbornRules.step(marked, 4, 160, false, true, true).readyAt());
        assertEquals(201, AirbornRules.step(marked, 4, 101, false, true, false).readyAt());
    }
}
