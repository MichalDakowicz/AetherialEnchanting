package aetherial.artifact;

/** Selection precedes placement checks, so these rates do not promise a relic in every selected chunk. */
public final class ArtifactEncounterRules {
    private static final int[] DENOMINATORS = {64, 12, 96, 12, 32, 16};

    private ArtifactEncounterRules() {}

    public static int denominator(int kind) {
        return DENOMINATORS[kind];
    }

    public static boolean selected(long seed, int x, int z, int kind) {
        // Keep the existing seed/coordinate/kind hash: changing the balance must not add a fresh random
        // draw on reload. The caller still limits these deterministic trials to newly generated chunks.
        long mixed = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL)
            ^ (kind * 0x165667B19E3779F9L);
        mixed ^= mixed >>> 33;
        mixed *= 0xff51afd7ed558ccdL;
        mixed ^= mixed >>> 33;
        return Long.remainderUnsigned(mixed, denominator(kind)) == 0;
    }
}
