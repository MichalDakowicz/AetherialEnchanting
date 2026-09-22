package aetherial.essence;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The guard on the split that a gametest used to carry.
 *
 * <p>This is the same property {@code essence_scatter_adds_up} was written for — <i>the motes add up, and none
 * of them is worth nothing</i> — asked of the arithmetic directly instead of through a world. The gametest kept
 * its answer in the level's entity storage, which is only as reliable as where the gametest framework happened
 * to place the test that run; the failure that produced is written up in {@code EssenceOrbTests}.
 */
class EssenceScatterTest {
    @Test
    @DisplayName("a scatter adds up to exactly what was scattered")
    void scatterAddsUp() {
        for (int points = 1; points <= 500; points++) {
            int total = 0;
            for (int mote : EssenceScatter.split(points)) {
                total += mote;
            }
            assertEquals(points, total, "scattering " + points + " produced motes worth " + total);
        }
    }

    @Test
    @DisplayName("no mote is worth nothing, and none is over the cap")
    void everyMoteIsCollectableAndCapped() {
        for (int points = 1; points <= 500; points++) {
            for (int mote : EssenceScatter.split(points)) {
                assertTrue(mote > 0, "scattering " + points + " produced a mote worth " + mote);
                assertTrue(mote <= EssenceScatter.MAX_PER_ORB,
                    "scattering " + points + " produced a mote worth " + mote);
            }
        }
    }

    @Test
    @DisplayName("a hundred is five motes, four full and a remainder")
    void theWorkedExample() {
        assertArrayEquals(new int[] {24, 24, 24, 24, 4}, EssenceScatter.split(100));
    }

    @Test
    @DisplayName("a scatter that fills the cap exactly is not given an empty mote")
    void anExactMultipleHasNoRemainder() {
        assertArrayEquals(new int[] {24}, EssenceScatter.split(EssenceScatter.MAX_PER_ORB));
        assertArrayEquals(new int[] {24, 24}, EssenceScatter.split(EssenceScatter.MAX_PER_ORB * 2));
    }

    @Test
    @DisplayName("one point is one mote worth one, not a mote worth nothing")
    void theSmallestScatter() {
        assertArrayEquals(new int[] {1}, EssenceScatter.split(1));
    }

    @Test
    @DisplayName("nothing scatters nothing, and neither does a negative")
    void nothingScattersNothing() {
        assertEquals(0, EssenceScatter.moteCount(0));
        assertEquals(0, EssenceScatter.split(0).length);
        assertEquals(0, EssenceScatter.moteCount(-1));
        assertEquals(0, EssenceScatter.split(-1).length);
        assertEquals(0, EssenceScatter.moteCount(Integer.MIN_VALUE));
        assertEquals(0, EssenceScatter.split(Integer.MIN_VALUE).length);
    }

    /**
     * The count for an absurd scatter is still a count, and a positive one.
     *
     * <p>Asked of {@link EssenceScatter#moteCount} alone and never of {@code split}, because the array that
     * would go with it is eighty-nine million entries. The rounding idiom this class deliberately avoids —
     * {@code (points + MAX - 1) / MAX} — overflows here and reports a <i>negative</i> count, which
     * {@code split} would reject with a negative-array-size exception. This mod has been bitten by
     * exactly that shape once already, in the vein-mining clamp, so it is pinned rather than trusted.
     */
    @Test
    @DisplayName("the largest possible scatter does not overflow into nothing")
    void theLargestScatterStillScatters() {
        int count = EssenceScatter.moteCount(Integer.MAX_VALUE);
        assertTrue(count > 0, "the largest possible scatter produced " + count + " motes");
        assertEquals(Integer.MAX_VALUE / EssenceScatter.MAX_PER_ORB + 1, count);
    }
}
