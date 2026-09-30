package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AutoLoaderStateTest {
    @Test
    void automaticTimeRoundsUpFromManualChargeIncludingQuickCharge() {
        assertEquals(38, AutoLoaderState.duration(25, 1));
        assertEquals(32, AutoLoaderState.duration(25, 2));
        assertEquals(15, AutoLoaderState.duration(10, 1));
        assertEquals(13, AutoLoaderState.duration(10, 2));
    }

    @Test
    void countdownStopsAtReadyUntilAmmoCanBeDrawn() {
        AutoLoaderState state = new AutoLoaderState(2, 1);
        assertEquals(new AutoLoaderState(1, 1), state.tick());
        assertEquals(new AutoLoaderState(0, 1), state.tick().tick());
        assertEquals(new AutoLoaderState(0, 1), state.tick().tick().tick());
    }

    @Test
    void levelOneQueuesOneExtraShotAndTheShotOfThatLoadEndsTheChain() {
        AutoLoaderState first = AutoLoaderState.afterShot(null, 1, 38);
        assertEquals(new AutoLoaderState(38, 1), first);
        assertNull(AutoLoaderState.afterShot(new AutoLoaderState(0, 1), 1, 38));
    }

    @Test
    void levelTwoQueuesTwoExtraShotsAndTheThirdLoadNeverComes() {
        AutoLoaderState second = AutoLoaderState.afterShot(null, 2, 32);
        assertEquals(new AutoLoaderState(32, 1), second);
        AutoLoaderState third = AutoLoaderState.afterShot(new AutoLoaderState(0, 1), 2, 32);
        assertEquals(new AutoLoaderState(32, 2), third);
        assertNull(AutoLoaderState.afterShot(new AutoLoaderState(0, 2), 2, 32));
    }

    /** The endless chain: an automatic load whose state was dropped before its shot looked like a first shot. */
    @Test
    void theChainsOwnLoadKeepsItsStageUntilTheShotWhileAnyOtherLoadDropsIt() {
        assertTrue(new AutoLoaderState(0, 1).survivesCharge());
        assertTrue(new AutoLoaderState(0, 2).survivesCharge());
        assertFalse(new AutoLoaderState(1, 1).survivesCharge());
        assertFalse(new AutoLoaderState(32, 2).survivesCharge());
    }
}
