package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LandmarkSpreadTest {
    @Test
    void aLoneShotFliesStraight() {
        assertEquals(0.0F, LandmarkSpread.angle(0, 1, 10.0F));
    }

    @Test
    void vanillaMultishotIsTheCentreThenOneSideThenTheOther() {
        // Vanilla flips its direction after each projectile, so the second arrow takes the negative side.
        assertEquals(0.0F, LandmarkSpread.angle(0, 3, 10.0F));
        assertEquals(-10.0F, LandmarkSpread.angle(1, 3, 10.0F));
        assertEquals(10.0F, LandmarkSpread.angle(2, 3, 10.0F));
    }

    @Test
    void everyCountMatchesTheVanillaLoopBitForBit() {
        for (int count = 1; count <= 7; count++) {
            for (float maxAngle : new float[] {0.0F, 10.0F, 20.0F, 7.3F}) {
                float[] vanilla = vanillaAngles(count, maxAngle);
                for (int i = 0; i < count; i++) {
                    assertEquals(vanilla[i], LandmarkSpread.angle(i, count, maxAngle),
                        "projectile " + i + " of " + count + " at " + maxAngle);
                }
            }
        }
    }

    @Test
    void anEvenCountStraddlesTheCrosshair() {
        // Two arrows at a ten-degree spread: vanilla offsets the pair so neither flies down the middle.
        assertEquals(10.0F, LandmarkSpread.angle(0, 2, 10.0F));
        assertEquals(-10.0F, LandmarkSpread.angle(1, 2, 10.0F));
        // Four: steps of a third of twenty degrees, offset half a step, so the first flies a third of ten off centre.
        assertEquals(10.0F / 3.0F, LandmarkSpread.angle(0, 4, 10.0F), 1.0E-5F);
    }

    @Test
    void anIndexOutsideTheVolleyIsRefused() {
        assertThrows(IndexOutOfBoundsException.class, () -> LandmarkSpread.angle(3, 3, 10.0F));
        assertThrows(IndexOutOfBoundsException.class, () -> LandmarkSpread.angle(-1, 3, 10.0F));
    }

    /** {@code ProjectileWeaponItem.shoot}'s angle loop as 26.2 writes it, for a volley with no empty stacks. */
    private static float[] vanillaAngles(int count, float maxAngle) {
        float angleStep = count == 1 ? 0.0F : 2.0F * maxAngle / (count - 1);
        float angleOffset = (count - 1) % 2 * angleStep / 2.0F;
        float direction = 1.0F;
        float[] angles = new float[count];
        for (int i = 0; i < count; i++) {
            angles[i] = angleOffset + direction * ((i + 1) / 2) * angleStep;
            direction = -direction;
        }
        return angles;
    }
}
