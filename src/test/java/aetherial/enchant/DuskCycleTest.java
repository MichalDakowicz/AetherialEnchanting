package aetherial.enchant;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class DuskCycleTest {
    @Test void dayNightWrap() {
        assertTrue(DuskCycle.day(0));
        assertTrue(DuskCycle.day(11999));
        assertFalse(DuskCycle.day(12000));
        assertFalse(DuskCycle.day(23999));
        assertTrue(DuskCycle.day(24000));
    }

    @Test void startsAfterOneEquippedSecondThenRepeats() {
        DuskCycle.Equipped timer = new DuskCycle.Equipped();
        Object stack = new Object();
        for (int second = 0; second < 3; second++) {
            for (int i = 0; i < 19; i++) assertFalse(timer.tick(stack));
            assertTrue(timer.tick(stack));
        }
    }

    @Test void separateStackTimersAndUnequippingReset() {
        DuskCycle.Equipped timer = new DuskCycle.Equipped();
        Object first = new Object();
        Object second = new Object();
        for (int i = 0; i < 10; i++) assertFalse(timer.tick(first));
        for (int i = 0; i < 9; i++) {
            assertFalse(timer.tick(first));
            assertFalse(timer.tick(second));
        }
        assertTrue(timer.tick(first));
        assertFalse(timer.tick(second));
        timer.retain(Set.of(second));
        for (int i = 0; i < 19; i++) assertFalse(timer.tick(first));
        assertTrue(timer.tick(first));
        for (int i = 0; i < 9; i++) assertFalse(timer.tick(second));
        assertTrue(timer.tick(second));
    }
}
