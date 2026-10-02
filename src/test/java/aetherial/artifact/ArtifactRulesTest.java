package aetherial.artifact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class ArtifactRulesTest {
    @Test
    void sharedPoolsHaveExclusiveBoundaryAndRejectUncreditedKills() {
        assertEquals("hunters_prism", ArtifactRewardPool.reward("shulker", 0, true, false, .009999));
        assertEquals("seekers_eye", ArtifactRewardPool.reward("shulker", 0, true, false, .01));
        assertNull(ArtifactRewardPool.reward("shulker", 0, true, false, .06));
        assertEquals("rebound_core", ArtifactRewardPool.reward("breeze", 0, true, false, .079999));
        assertEquals("forked_stormstone", ArtifactRewardPool.reward("breeze", 0, true, false, .08));
        assertNull(ArtifactRewardPool.reward("breeze", 0, false, false, 0));
        assertNull(ArtifactRewardPool.reward("breeze", 0, true, true, 0));
        assertEquals("stormglass", ArtifactRewardPool.reward("phantom", 0, true, false, .009));
        assertEquals("storm_plume", ArtifactRewardPool.reward("phantom", 0, true, false, .01));
    }

    @Test
    void onlyLargeMagmaPhaseRolls() {
        assertNull(ArtifactRewardPool.reward("magma_cube", 3, true, false, 0));
        assertEquals("emberheart", ArtifactRewardPool.reward("magma_cube", 4, true, false, .049999));
        assertNull(ArtifactRewardPool.reward("magma_cube", 4, true, false, .05));
    }

    @Test
    void firstGatedCrossingPaysOnce() {
        assertNull(AeArtifactGates.requirement("airborn", 0, 1));
        assertEquals("stormglass", AeArtifactGates.requirement("airborn", 1, 2));
        assertNull(AeArtifactGates.requirement("airborn", 2, 3));
        assertEquals("verdant_spindle", AeArtifactGates.requirement("timber", 4, 5));
        assertEquals("verdant_spindle", AeArtifactGates.requirement("harvester", 2, 3));
        assertNull(AeArtifactGates.requirement("suspend", 0, 3));
    }

    @Test
    void chestTablesGiveOneGenerationOpportunityPerListedReward() {
        assertEquals(List.of("essence_vessel", "rune:renewal"),
            ArtifactChestRules.roll("chests/buried_treasure", () -> 0));
        assertEquals(List.of("verdant_spindle", "crimson_chalice", "rune:soulbound"),
            ArtifactChestRules.roll("chests/woodland_mansion", () -> 0));
        assertEquals(List.of("rune:stasis"), ArtifactChestRules.roll("chests/ancient_city", () -> 0));
        assertEquals(List.of("rune:phantom_mantle", "rune:aim_assist"),
            ArtifactChestRules.roll("chests/end_city_treasure", () -> 0));
        assertEquals(List.of("horizon_dial"), ArtifactChestRules.roll("chests/stronghold_library", () -> 0));
        assertEquals(List.of("clockwork_scarab"),
            ArtifactChestRules.roll("chests/trial_chambers/reward", () -> 0));
        AtomicInteger draws = new AtomicInteger();
        assertTrue(ArtifactChestRules.roll("chests/woodland_mansion", () -> {
            draws.incrementAndGet();
            return 1;
        }).isEmpty());
        assertEquals(3, draws.get());
        assertTrue(ArtifactChestRules.roll("entities/shulker", () -> {
            throw new AssertionError("unqualified loot should never roll");
        }).isEmpty());
    }

    @Test
    void completeGateRosterMatchesReferenceAndChargesOnlyFirstCrossing() {
        Map<String, String> first = Map.ofEntries(
            Map.entry("phantom_mantle", "skybound_heart"),
            Map.entry("stasis", "still_hourglass"),
            Map.entry("aim_assist", "hunters_prism"),
            Map.entry("soulbound", "soul_anchor"),
            Map.entry("ricochet", "rebound_core"),
            Map.entry("renewal", "essence_vessel"),
            Map.entry("vein_mining", "deepcore_geode"),
            Map.entry("pearlshot", "rift_pearl"),
            Map.entry("cinderline", "emberheart"),
            Map.entry("auto_smelt", "furnace_ember"));
        Map<String, String> upper = Map.ofEntries(
            Map.entry("grounding", "4:nullstone"),
            Map.entry("timber", "5:verdant_spindle"),
            Map.entry("siphon", "3:crimson_chalice"),
            Map.entry("arcing", "3:forked_stormstone"),
            Map.entry("pilfer", "3:usurpers_coin"),
            Map.entry("airborn", "2:stormglass"),
            Map.entry("echo", "3:echo_bell"),
            Map.entry("harvester", "3:verdant_spindle"),
            Map.entry("longreach", "3:horizon_dial"),
            Map.entry("autoloader", "2:clockwork_scarab"),
            Map.entry("vision", "2:abyssal_iris"));
        assertEquals(21, first.size() + upper.size());
        first.forEach((enchantment, artifact) -> {
            assertEquals(artifact, AeArtifactGates.requirement(enchantment, 0, 1));
            assertNull(AeArtifactGates.requirement(enchantment, 1, 2));
        });
        upper.forEach((enchantment, encoded) -> {
            int threshold = Integer.parseInt(encoded.substring(0, 1));
            String artifact = encoded.substring(2);
            assertNull(AeArtifactGates.requirement(enchantment, 0, threshold - 1));
            assertEquals(artifact, AeArtifactGates.requirement(enchantment, threshold - 1, threshold));
            assertNull(AeArtifactGates.requirement(enchantment, threshold, threshold + 1));
        });
        for (String free : List.of("suspend", "double_hook", "recall")) {
            assertNull(AeArtifactGates.requirement(free, 0, 255));
        }
    }
}
