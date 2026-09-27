package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WranglerPullTest {
    @Test
    void increasesVanillaPullAtEachLevelAndCapsAtThree() {
        assertEquals(1.0, WranglerPull.multiplier(0));
        assertEquals(2.0, WranglerPull.multiplier(1));
        assertEquals(3.0, WranglerPull.multiplier(2));
        assertEquals(4.0, WranglerPull.multiplier(3));
        assertEquals(4.0, WranglerPull.multiplier(4));
    }
}
