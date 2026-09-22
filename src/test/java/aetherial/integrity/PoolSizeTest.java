package aetherial.integrity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * How big a pool an item earns, tested for its rules rather than its numbers.
 *
 * <p>{@link PoolSize#BASE} and {@link PoolSize#PER_DEPTH} are provisional, so almost nothing here asserts a
 * figure. What is asserted is what the rest of the mod relies on when they are retuned: that a §9 enchantment
 * at level one gets a pool at all, that depth makes it bigger, that two enchantments get more than one, and
 * that "no pool" and "an empty pool" stay different answers.
 */
class PoolSizeTest {
    @Test
    @DisplayName("gives a backlash-native enchantment at level one a real pool")
    void hasAFloor() {
        // Depth zero is not a mistake: Siphon, Echo, Arcing and Stasis declare BacklashTiming.BASE and are
        // dangerous at levels vanilla itself would grant. A size that was purely a multiple of depth would give
        // them nothing -- which Integrity clamps to a pool permanently at zero, so the enchantment would put
        // its own item into section 8's depleted state the moment it was applied.
        assertTrue(PoolSize.forDepth(0) > 0);
        assertTrue(PoolSize.forDepths(0) > 0);
    }

    @Test
    @DisplayName("makes a deeper loan a bigger budget")
    void scalesWithDepth() {
        // The answer to still-open 22, and the reason the flat reading lost: a deeper item already backlashes
        // more often, so an equal budget would make the deepest levels run dry fastest while also costing the
        // most to reach.
        for (int depth = 0; depth < 12; depth++) {
            assertTrue(PoolSize.forDepth(depth + 1) > PoolSize.forDepth(depth),
                    "depth " + (depth + 1) + " earned no more than depth " + depth);
        }
    }

    @Test
    @DisplayName("gives an item borrowing twice a bigger budget than one borrowing once")
    void sumsOverEnchantments() {
        // Mirrors BacklashChance.drain, which charges per firing -- so a sword with two dangerous enchantments
        // spends twice as fast. The two together are what keep a heavily enchanted item comparable in how long
        // it lasts while being far more dangerous per use.
        assertEquals(PoolSize.forDepth(2) + PoolSize.forDepth(5), PoolSize.forDepths(2, 5));
        assertTrue(PoolSize.forDepths(1, 1) > PoolSize.forDepths(1));
    }

    @Test
    @DisplayName("answers zero for an item with nothing dangerous on it")
    void answersZeroForNothing() {
        // The signal for "this item should not have a pool at all", which is a different statement from "this
        // item has an empty pool" -- the second is section 8's depleted state, and an item that cannot backlash
        // must never be put in it. AeIntegrityGrant reads this as "clear the component".
        assertEquals(0, PoolSize.forDepths());
    }

    @Test
    @DisplayName("never grants more than the bar can draw")
    void staysUnderTheCeiling() {
        // MAX is a bound rather than a tuning number: the pool is drawn in a fixed number of pixels, so a pool
        // of thousands would be a bar that never visibly moves.
        assertTrue(PoolSize.forDepths(200, 200, 200) <= PoolSize.MAX);
        assertTrue(PoolSize.forDepth(1000) >= PoolSize.MAX || PoolSize.forDepths(1000) == PoolSize.MAX);
    }

    @Test
    @DisplayName("treats a negative depth as no depth rather than as a discount")
    void clampsNegativeDepth() {
        // OverCap.depthPastCap never returns one, but this reads numbers off an item component that a command
        // or an older rule may have written, and a negative subtracting from the floor would hand a stranger
        // item a smaller pool.
        assertEquals(PoolSize.forDepth(0), PoolSize.forDepth(-4));
    }
}
