package aetherial.artifact;

import java.util.Map;

/** One uniform draw per actual eligible death, including mutually exclusive outcomes. */
public final class ArtifactRewardPool {
    private static final Map<String, String[]> POOLS = Map.ofEntries(
        Map.entry("shulker", new String[] {"hunters_prism", "seekers_eye"}),
        Map.entry("evoker", new String[] {"soul_anchor"}),
        Map.entry("breeze", new String[] {"rebound_core", "forked_stormstone"}),
        Map.entry("ravager", new String[] {"usurpers_coin"}),
        Map.entry("phantom", new String[] {"stormglass", "storm_plume"}),
        Map.entry("enderman", new String[] {"rift_pearl"}),
        Map.entry("magma_cube", new String[] {"emberheart"}),
        Map.entry("guardian", new String[] {"abyssal_iris"}),
        Map.entry("blaze", new String[] {"furnace_ember"}));
    private static final Map<String, double[]> LIMITS = Map.ofEntries(
        Map.entry("shulker", new double[] {.01, .06}),
        Map.entry("evoker", new double[] {.03}),
        Map.entry("breeze", new double[] {.08, .12}),
        Map.entry("ravager", new double[] {.05}),
        Map.entry("phantom", new double[] {.01, .06}),
        Map.entry("enderman", new double[] {.02}),
        Map.entry("magma_cube", new double[] {.05}),
        Map.entry("guardian", new double[] {.03}),
        Map.entry("blaze", new double[] {.05}));

    private ArtifactRewardPool() {}

    public static String reward(String mobPath, int magmaSize, boolean playerCredited, boolean returned,
                                double draw) {
        if (!playerCredited || returned || draw < 0 || draw >= 1
                || (mobPath.equals("magma_cube") && magmaSize < 4)) return null;
        String[] rewards = POOLS.get(mobPath);
        if (rewards == null) return null;
        double[] limits = LIMITS.get(mobPath);
        for (int i = 0; i < rewards.length; i++) {
            if (draw < limits[i]) return rewards[i];
        }
        return null;
    }
}
