package aetherial.enchant;

import java.util.Set;

/** Reviewed categories are explicit IDs; a namespace or an over-cap level is not a category. */
public final class EnchantmentProfile {
    private static final Set<String> CORE = Set.of(
        "phantom_mantle", "stasis", "aim_assist", "soulbound", "ricochet", "renewal");
    private static final Set<String> AETHERIAL = Set.of(
        "phantom_mantle", "stasis", "aim_assist", "soulbound", "ricochet", "renewal",
        "grounding", "vein_mining", "timber", "siphon", "arcing", "pilfer", "airborn",
        "pearlshot", "echo", "harvester", "longreach", "suspend", "autoloader",
        "cinderline", "vision", "auto_smelt", "double_hook", "recall", "frostbite", "lightning_strike", "shepherd", "prospector");
    private static final Set<String> RUNES = Set.of(
        "phantom_mantle", "stasis", "aim_assist", "soulbound", "renewal");

    private EnchantmentProfile() {}

    public static boolean isAetherial(String namespace, String path) {
        return "aetherial".equals(namespace) && AETHERIAL.contains(path);
    }

    public static boolean isRune(String namespace, String path) {
        return "aetherial".equals(namespace) && RUNES.contains(path);
    }

    public static boolean isCore(String namespace, String path) {
        return "aetherial".equals(namespace) && CORE.contains(path);
    }

    public static Set<String> aetherialPaths() {
        return AETHERIAL;
    }

    public static Set<String> runePaths() {
        return RUNES;
    }
}
