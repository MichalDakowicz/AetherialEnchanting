package aetherial.artifact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArtifactEncounterRulesTest {
    @Test
    void selectionDenominatorsFollowEncounterOrder() {
        int[] expected = {64, 12, 96, 12, 32, 16};
        for (int kind = 0; kind < expected.length; kind++) {
            assertEquals(expected[kind], ArtifactEncounterRules.denominator(kind), "kind " + kind);
        }
    }

    @Test
    void fixedSeedAndSignedCoordinateTrialsKeepExistingHash() {
        int[][] winners = {{-185, -49}, {-233, -224}, {-232, -156}, {-253, -245}, {-240, -212}, {-241, -230}};
        for (int kind = 0; kind < winners.length; kind++) {
            for (int x : winners[kind]) {
                assertTrue(ArtifactEncounterRules.selected(71237, x, -91, kind), "kind " + kind);
                assertFalse(ArtifactEncounterRules.selected(71237, x + 1, -91, kind), "kind " + kind);
            }
        }
    }

    @Test
    void deterministicChunkSampleMatchesSelectionRates() {
        double[] rates = {1.0 / 64, 1.0 / 12, 1.0 / 96, 1.0 / 12, 1.0 / 32, 1.0 / 16};
        for (int kind = 0; kind < rates.length; kind++) {
            int selected = 0;
            for (int x = -256; x < 256; x++) {
                for (int z = -256; z < 256; z++) {
                    if (ArtifactEncounterRules.selected(71237, x, z, kind)) selected++;
                }
            }
            // The sample is fixed, not random test flakiness. Allow distribution variance while rejecting
            // the former denominators; a winning trial still needs the caller's placement checks.
            double expected = 512 * 512 * rates[kind];
            assertEquals(expected, selected, expected * .08, "kind " + kind);
        }
    }
}
