package aetherial.essence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The lush caves' essence, tested for its rules rather than its numbers — every constant is provisional.
 */
class CaveEssenceTest {
    @Test
    @DisplayName("a harvest pays sometimes, and nothing otherwise")
    void harvestIsAChance() {
        assertEquals(CaveEssence.HARVEST_POINTS, CaveEssence.forHarvest(0.0));
        assertEquals(0, CaveEssence.forHarvest(CaveEssence.HARVEST_CHANCE));
        assertEquals(0, CaveEssence.forHarvest(0.999));
    }

    @Test
    @DisplayName("a harvest pays less than a kill's floor could ever be tuned to replace")
    void harvestStaysSmall() {
        // Section 10: kills are the renewable floor. An expected harvest worth more than one essence would make a
        // bed of azaleas a better farm than a mob grinder, which is the decoration-becomes-a-farm failure.
        assertTrue(CaveEssence.HARVEST_CHANCE * CaveEssence.HARVEST_POINTS < 1.0);
    }

    @Test
    @DisplayName("loose motes come in every size from the smallest to the largest, and never outside")
    void ambientSizes() {
        assertEquals(0, CaveEssence.forAmbient(CaveEssence.AMBIENT_CHANCE, 0.0));
        assertEquals(CaveEssence.AMBIENT_MIN, CaveEssence.forAmbient(0.0, 0.0));
        assertEquals(CaveEssence.AMBIENT_MAX, CaveEssence.forAmbient(0.0, 0.9999));
        assertEquals(CaveEssence.AMBIENT_MAX, CaveEssence.forAmbient(0.0, 1.0));
        for (double size = 0.0; size < 1.0; size += 0.01) {
            int points = CaveEssence.forAmbient(0.0, size);
            assertTrue(points >= CaveEssence.AMBIENT_MIN && points <= CaveEssence.AMBIENT_MAX);
        }
    }

    @Test
    @DisplayName("considers each player once per interval, and not all players on the same tick")
    void ambientIsStaggered() {
        int hits = 0;
        for (long tick = 0; tick < CaveEssence.AMBIENT_INTERVAL_TICKS * 3L; tick++) {
            if (CaveEssence.isAmbientTick(tick, 7)) {
                hits++;
            }
        }
        assertEquals(3, hits);

        long firstForOne = -1;
        long firstForTwo = -1;
        for (long tick = 0; tick < CaveEssence.AMBIENT_INTERVAL_TICKS; tick++) {
            if (firstForOne < 0 && CaveEssence.isAmbientTick(tick, 1)) firstForOne = tick;
            if (firstForTwo < 0 && CaveEssence.isAmbientTick(tick, 2)) firstForTwo = tick;
        }
        assertTrue(firstForOne != firstForTwo);
    }
}
