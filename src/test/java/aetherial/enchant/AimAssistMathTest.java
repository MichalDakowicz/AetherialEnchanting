package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import aetherial.enchant.AimAssistMath.Direction;

class AimAssistMathTest {
    @Test
    void higherLevelsWidenLockCone() {
        for (int level = 1; level <= 3; level++) {
            assertTrue(AimAssistMath.insideCone(Math.cos(Math.toRadians(4.0 * level - 0.1)), level));
            assertFalse(AimAssistMath.insideCone(Math.cos(Math.toRadians(4.0 * level + 0.1)), level));
        }
        assertFalse(AimAssistMath.insideCone(1.0, 0));
    }

    @Test
    void powerAddsFourBlocksPerLevel() {
        assertEquals(32.0, AimAssistMath.range(0));
        assertEquals(36.0, AimAssistMath.range(1));
        assertEquals(60.0, AimAssistMath.range(7));
    }

    @Test
    void eachLevelCapsTurnAndPreservesSpeed() {
        Direction original = new Direction(0.0, 0.0, 3.0);
        Direction target = new Direction(3.0, 0.0, 0.0);
        assertEquals(original, AimAssistMath.turn(original, target, 0));
        for (int level = 1; level <= 3; level++) {
            Direction turned = AimAssistMath.turn(original, target, level);
            assertEquals(3.0, turned.length(), 1.0E-10);
            assertEquals(2.0 * level, Math.toDegrees(Math.atan2(turned.x(), turned.z())), 1.0E-10);
        }
        Direction near = new Direction(0.01, 0.0, 3.0);
        assertEquals(3.0, AimAssistMath.turn(original, near, 1).length(), 1.0E-10);
        assertEquals(0.0, AimAssistMath.turn(new Direction(0.0, 0.0, 0.0), target, 1).length(), 0.0);
    }

    @Test
    void targetExactlyBehindStillTurns() {
        Direction turned = AimAssistMath.turn(new Direction(0.0, 0.0, 3.0),
            new Direction(0.0, 0.0, -1.0), 3);
        assertEquals(3.0, turned.length(), 1.0E-10);
        assertEquals(6.0, Math.toDegrees(Math.acos(turned.z() / turned.length())), 1.0E-10);
    }

    @Test
    void volleyDeviationPreservesSpeedAndDistinctMultishotDirections() {
        Direction middle = AimAssistMath.deviate(new Direction(0.0, 0.0, 3.0), 30.0, 15.0);
        Direction side = AimAssistMath.deviate(new Direction(0.5, 0.0, 3.0), 30.0, 15.0);
        assertEquals(3.0, middle.length(), 1.0E-10);
        assertEquals(Math.hypot(0.5, 3.0), side.length(), 1.0E-10);
        assertTrue(middle.x() < -1.0 && middle.y() < -0.5);
        assertTrue(Math.abs(side.x() - middle.x()) > 0.1);
    }
}
