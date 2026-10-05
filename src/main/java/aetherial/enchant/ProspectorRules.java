package aetherial.enchant;

/** Game-free reveal timing and probability. */
public final class ProspectorRules {
    public static final int RADIUS = 8;
    public static final int REVEAL_TICKS = 60;
    public static final int COOLDOWN_TICKS = 200;

    private ProspectorRules() {}

    public static double chance(int level) {
        return level <= 0 ? 0.0 : Math.min(level, 3) * 2 / 100.0;
    }

    public static boolean activates(int level, double roll) {
        return roll >= 0.0 && roll < chance(level);
    }

    public static boolean active(long now, long until) {
        return now < until;
    }

    /** Colors describe the mineral, not the host stone; deepslate and Nether variants share a hue. */
    public static int oreColor(String blockPath) {
        if (blockPath.contains("redstone") || blockPath.contains("ruby")) return 0xFFE34B43;
        if (blockPath.contains("diamond")) return 0xFF5DD9D2;
        if (blockPath.contains("emerald")) return 0xFF3BD36B;
        if (blockPath.contains("lapis") || blockPath.contains("sapphire")) return 0xFF4778D8;
        if (blockPath.contains("coal")) return 0xFF76767B;
        if (blockPath.contains("copper")) return 0xFFD88454;
        if (blockPath.contains("iron")) return 0xFFD0AF88;
        if (blockPath.contains("gold")) return 0xFFF5CB50;
        if (blockPath.contains("quartz") || blockPath.contains("silver")) return 0xFFE8E5DB;
        if (blockPath.contains("amethyst")) return 0xFFAE80D6;
        if (blockPath.contains("ancient_debris") || blockPath.contains("netherite")) return 0xFF946855;
        // A named ore from another mod has no server-side texture color. Use a stable mineral-like hue so
        // it remains distinguishable through walls and false outlines can use the same presentation.
        int[] fallback = {0xFFE9BA69, 0xFF8CC9C1, 0xFFB69ACB, 0xFFC58E83};
        return fallback[Math.floorMod(blockPath.hashCode(), fallback.length)];
    }
}
