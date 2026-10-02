package aetherial.artifact;

import java.util.Map;

/** Game-free first-entry rules. The caller decides whether an operation is creation or paid transfer. */
public final class AeArtifactGates {
    private record Gate(int firstLevel, String artifact) {}

    private static final Map<String, Gate> GATES = Map.ofEntries(
        Map.entry("phantom_mantle", new Gate(1, "skybound_heart")),
        Map.entry("stasis", new Gate(1, "still_hourglass")),
        Map.entry("aim_assist", new Gate(1, "hunters_prism")),
        Map.entry("soulbound", new Gate(1, "soul_anchor")),
        Map.entry("ricochet", new Gate(1, "rebound_core")),
        Map.entry("renewal", new Gate(1, "essence_vessel")),
        Map.entry("grounding", new Gate(4, "nullstone")),
        Map.entry("vein_mining", new Gate(1, "deepcore_geode")),
        Map.entry("timber", new Gate(5, "verdant_spindle")),
        Map.entry("siphon", new Gate(3, "crimson_chalice")),
        Map.entry("arcing", new Gate(3, "forked_stormstone")),
        Map.entry("pilfer", new Gate(3, "usurpers_coin")),
        Map.entry("airborn", new Gate(2, "stormglass")),
        Map.entry("pearlshot", new Gate(1, "rift_pearl")),
        Map.entry("echo", new Gate(3, "echo_bell")),
        Map.entry("harvester", new Gate(3, "verdant_spindle")),
        Map.entry("longreach", new Gate(3, "horizon_dial")),
        Map.entry("autoloader", new Gate(2, "clockwork_scarab")),
        Map.entry("cinderline", new Gate(1, "emberheart")),
        Map.entry("vision", new Gate(2, "abyssal_iris")),
        Map.entry("auto_smelt", new Gate(1, "furnace_ember")));

    private AeArtifactGates() {}

    public static String requirement(String enchantmentPath, int currentLevel, int targetLevel) {
        Gate gate = GATES.get(enchantmentPath);
        return gate != null && currentLevel < gate.firstLevel && targetLevel >= gate.firstLevel
            ? gate.artifact : null;
    }
}
