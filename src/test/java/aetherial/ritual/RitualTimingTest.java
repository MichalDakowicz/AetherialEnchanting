package aetherial.ritual;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import aetherial.enchant.EnchantmentProfile;

class RitualTimingTest {
    @Test
    void sixReviewedCorePowersWinEvenAboveTheirOrdinaryMaximum() {
        for (String path : new String[]{"phantom_mantle", "stasis", "aim_assist", "soulbound", "ricochet", "renewal"}) {
            assertEquals(RitualTiming.CORE, RitualTiming.forEnchantment("aetherial", path, 1, 3));
            assertEquals(RitualTiming.CORE, RitualTiming.forEnchantment("aetherial", path, 4, 3));
        }
        assertFalse(EnchantmentProfile.isRune("aetherial", "ricochet"), "core importance must not require a Rune carrier");
    }

    @Test
    void reviewedAetherialPowersUseLongTimingWithoutTreatingEveryModPowerAsAetherial() {
        for (String path : EnchantmentProfile.aetherialPaths()) {
            assertEquals(EnchantmentProfile.isCore("aetherial", path) ? RitualTiming.CORE : RitualTiming.AETHERIAL,
                RitualTiming.forEnchantment("aetherial", path, 3, 3));
        }
        assertEquals(RitualTiming.STANDARD, RitualTiming.forEnchantment("aetherial", "highstep", 3, 3));
        assertEquals(RitualTiming.STANDARD, RitualTiming.forEnchantment("other", "stasis", 1, 3));
    }

    @Test
    void actualChosenLevelDistinguishesOrdinaryAndBorrowedPower() {
        assertEquals(RitualTiming.STANDARD, RitualTiming.forEnchantment("minecraft", "sharpness", 5, 5));
        assertEquals(RitualTiming.OVER_LEVEL, RitualTiming.forEnchantment("minecraft", "sharpness", 6, 5));
        assertEquals(RitualTiming.OVER_LEVEL, RitualTiming.forEnchantment("aetherial", "arcing", 4, 3));
    }

    @Test
    void mixedSelectionsKeepTheirLongestTimingRegardlessOfOrder() {
        assertEquals(RitualTiming.CORE, RitualTiming.STANDARD.longer(RitualTiming.CORE).longer(RitualTiming.OVER_LEVEL));
        assertEquals(RitualTiming.CORE, RitualTiming.CORE.longer(RitualTiming.STANDARD).longer(RitualTiming.AETHERIAL));
        assertEquals(RitualTiming.OVER_LEVEL, RitualTiming.AETHERIAL.longer(RitualTiming.OVER_LEVEL));
    }
}
