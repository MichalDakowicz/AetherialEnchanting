package aetherial.ritual;

/** A power's visual language never introduces ingredients, risk or an entity. */
public enum RitualMotif {
    NONE(null), FORGE("forge_breath"), SURGE("arcing_surge"), WINGS("phantom_mantle");

    private final String asset;

    RitualMotif(String asset) {
        this.asset = asset;
    }

    public String asset() {
        return this.asset;
    }

    public static RitualMotif forEnchantment(String id) {
        return switch (id) {
            case "aetherial:auto_smelt", "minecraft:fire_aspect", "minecraft:flame" -> FORGE;
            case "aetherial:arcing" -> SURGE;
            case "aetherial:phantom_mantle" -> WINGS;
            default -> NONE;
        };
    }
}
