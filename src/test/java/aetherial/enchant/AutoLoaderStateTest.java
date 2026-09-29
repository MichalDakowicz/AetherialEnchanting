package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
