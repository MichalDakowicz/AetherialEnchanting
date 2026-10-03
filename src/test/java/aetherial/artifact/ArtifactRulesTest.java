package aetherial.artifact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class ArtifactRulesTest {
    @Test
    void sharedPoolsHaveExclusiveBoundaryAndRejectUncreditedKills() {
        sharedBoundary("shulker", "hunters_prism", .06, "seekers_eye", .18);
        sharedBoundary("breeze", "rebound_core", .18, "forked_stormstone", .28);
        sharedBoundary("phantom", "stormglass", .06, "storm_plume", .18);
    }

    private static void sharedBoundary(String mob, String first, double boundary, String second, double end) {
        assertEquals(first, ArtifactRewardPool.reward(mob, 0, true, false, 0));
        assertEquals(first, ArtifactRewardPool.reward(mob, 0, true, false, Math.nextDown(boundary)));
        assertEquals(second, ArtifactRewardPool.reward(mob, 0, true, false, boundary));
        assertEquals(second, ArtifactRewardPool.reward(mob, 0, true, false, Math.nextDown(end)));
        assertNull(ArtifactRewardPool.reward(mob, 0, true, false, end));
        assertNull(ArtifactRewardPool.reward(mob, 0, true, false, Math.nextUp(end)));
    }

    @Test
    void allMobProbabilitiesAreAbsoluteSharesOfOneUniformDraw() {
        Map<String, Map<String, Integer>> expected = Map.ofEntries(
            Map.entry("shulker", Map.of("hunters_prism", 600, "seekers_eye", 1200)),
            Map.entry("evoker", Map.of("soul_anchor", 2000)),
            Map.entry("breeze", Map.of("rebound_core", 1800, "forked_stormstone", 1000)),
            Map.entry("ravager", Map.of("usurpers_coin", 1200)),
            Map.entry("phantom", Map.of("stormglass", 600, "storm_plume", 1200)),
            Map.entry("enderman", Map.of("rift_pearl", 500)),
            Map.entry("magma_cube", Map.of("emberheart", 1000)),
            Map.entry("guardian", Map.of("abyssal_iris", 800)),
            Map.entry("blaze", Map.of("furnace_ember", 1200)));
        expected.forEach((mob, shares) -> {
            Map<String, Integer> counts = new HashMap<>();
            int misses = 0;
            for (int i = 0; i < 10_000; i++) {
                String reward = ArtifactRewardPool.reward(mob, 4, true, false, (i + .5) / 10_000);
                if (reward == null) misses++;
                else counts.merge(reward, 1, Integer::sum);
            }
            assertEquals(shares, counts, mob);
            assertEquals(10_000 - shares.values().stream().mapToInt(Integer::intValue).sum(), misses, mob);
        });
    }

    @Test
    void singleOutcomePoolsExcludeTheirUpperBoundary() {
        Map<String, Double> chances = Map.of("evoker", .20, "ravager", .12, "enderman", .05,
            "magma_cube", .10, "guardian", .08, "blaze", .12);
        chances.forEach((mob, chance) -> {
            String reward = ArtifactRewardPool.reward(mob, 4, true, false, 0);
            assertTrue(reward != null, mob);
            assertEquals(reward, ArtifactRewardPool.reward(mob, 4, true, false, Math.nextDown(chance)), mob);
            assertNull(ArtifactRewardPool.reward(mob, 4, true, false, chance), mob);
        });
    }

    @Test
    void everyMobPoolRequiresPlayerCreditAndExcludesReturnedMobs() {
        for (String mob : List.of("shulker", "evoker", "breeze", "ravager", "phantom", "enderman",
                "magma_cube", "guardian", "blaze")) {
            assertNull(ArtifactRewardPool.reward(mob, 4, false, false, 0), mob);
            assertNull(ArtifactRewardPool.reward(mob, 4, true, true, 0), mob);
            assertNull(ArtifactRewardPool.reward(mob, 4, true, false, -Double.MIN_VALUE), mob);
            assertNull(ArtifactRewardPool.reward(mob, 4, true, false, 1), mob);
        }
        for (String mob : List.of("elder_guardian", "slime", "zombie", "pig", "wither", "ender_dragon")) {
            assertNull(ArtifactRewardPool.reward(mob, 4, true, false, 0), mob);
        }
    }

    @Test
    void onlyLargeMagmaPhaseRolls() {
        for (int size = 0; size < 4; size++) {
            assertNull(ArtifactRewardPool.reward("magma_cube", size, true, false, 0));
        }
        assertEquals("emberheart", ArtifactRewardPool.reward("magma_cube", 4, true, false, Math.nextDown(.10)));
        assertNull(ArtifactRewardPool.reward("magma_cube", 4, true, false, .10));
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
    void chestProbabilitiesAndPreparedRuneChancesMatchAuthorizedRates() {
        Map<String, List<ArtifactChestRules.Chance>> expected = Map.of(
            "chests/buried_treasure", List.of(new ArtifactChestRules.Chance("essence_vessel", .35),
                new ArtifactChestRules.Chance("rune:renewal", .005)),
            "chests/woodland_mansion", List.of(new ArtifactChestRules.Chance("verdant_spindle", .20),
                new ArtifactChestRules.Chance("crimson_chalice", .15),
                new ArtifactChestRules.Chance("rune:soulbound", .005)),
            "chests/stronghold_library", List.of(new ArtifactChestRules.Chance("horizon_dial", .40)),
            "chests/trial_chambers/reward", List.of(new ArtifactChestRules.Chance("clockwork_scarab", .20)),
            "chests/ancient_city", List.of(new ArtifactChestRules.Chance("rune:stasis", .005)),
            "chests/end_city_treasure", List.of(new ArtifactChestRules.Chance("rune:phantom_mantle", .005),
                new ArtifactChestRules.Chance("rune:aim_assist", .005)));
        expected.forEach((table, entries) -> {
            assertEquals(entries, ArtifactChestRules.entries(table), table);
            for (int target = 0; target < entries.size(); target++) {
                int chosen = target;
                ArtifactChestRules.Chance entry = entries.get(chosen);
                AtomicInteger draws = new AtomicInteger();
                assertEquals(List.of(entry.reward()), ArtifactChestRules.roll(table,
                    () -> draws.getAndIncrement() == chosen ? Math.nextDown(entry.probability()) : 1), table);
                assertEquals(entries.size(), draws.get(), table);
                draws.set(0);
                assertTrue(ArtifactChestRules.roll(table,
                    () -> draws.getAndIncrement() == chosen ? entry.probability() : 1).isEmpty(), table);
            }
        });
    }

    @Test
    void mansionDrawsAreIndependentAndCanAwardBothArtifactsWithoutRune() {
        assertEquals(List.of("verdant_spindle", "crimson_chalice"),
            ArtifactChestRules.roll("chests/woodland_mansion", () -> .10));
        AtomicInteger draws = new AtomicInteger();
        double[] values = {.20, .149, .005};
        assertEquals(List.of("crimson_chalice"), ArtifactChestRules.roll("chests/woodland_mansion",
            () -> values[draws.getAndIncrement()]));
        assertEquals(3, draws.get());
    }

    @Test
    void chestTableFiltersKeepAllTrialChestPathsAndExcludeOtherSources() {
        for (String suffix : List.of("reward", "reward_ominous", "supply", "corridor", "entrance",
                "intersection", "intersection_barrel")) {
            assertEquals(List.of("clockwork_scarab"),
                ArtifactChestRules.roll("chests/trial_chambers/" + suffix, () -> 0));
        }
        for (String table : List.of("chests/simple_dungeon", "chests/stronghold_corridor",
                "chests/stronghold_crossing", "chests/ancient_city_ice_box", "chests/trial_chambers",
                "spawners/trial_chamber/items_to_drop_when_ominous", "entities/breeze",
                "gameplay/fishing", "chests/village/village_fisher")) {
            assertTrue(ArtifactChestRules.roll(table, () -> {
                throw new AssertionError("unqualified table rolled: " + table);
            }).isEmpty());
        }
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
