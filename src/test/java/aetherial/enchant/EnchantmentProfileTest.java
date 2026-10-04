package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class EnchantmentProfileTest {
    @Test
    void reviewedRosterHasExactAetherialAndRuneSets() {
        assertEquals(27, EnchantmentProfile.aetherialPaths().size());
        assertEquals(5, EnchantmentProfile.runePaths().size());
        assertTrue(EnchantmentProfile.aetherialPaths().containsAll(EnchantmentProfile.runePaths()));
        for (String standard : new String[]{"pullback", "windbreaker", "rocketeer", "bubblestream",
                "replanter", "wrangler", "landmark", "highstep", "climber", "furrow",
                "curse_of_fragility", "curse_of_burden", "curse_of_slippery_hands",
                "curse_of_volatility", "curse_of_dusk", "curse_of_the_risen", "curse_of_overreach"}) {
            assertFalse(EnchantmentProfile.isAetherial("aetherial", standard), standard);
        }
        assertFalse(EnchantmentProfile.isAetherial("minecraft", "stasis"));
        assertFalse(EnchantmentProfile.isRune("minecraft", "renewal"));
    }
}
