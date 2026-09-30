package aetherial.enchant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DuskCycleTest {
    @Test void cadenceAndDayNightWrap() {
        assertFalse(DuskCycle.due(0));
        assertFalse(DuskCycle.due(399));
        assertTrue(DuskCycle.due(400));
        assertFalse(DuskCycle.due(401));
        assertTrue(DuskCycle.due(800));
        assertTrue(DuskCycle.day(0));
        assertTrue(DuskCycle.day(11999));
        assertFalse(DuskCycle.day(12000));
        assertFalse(DuskCycle.day(23999));
        assertTrue(DuskCycle.day(24000));
    }
}
