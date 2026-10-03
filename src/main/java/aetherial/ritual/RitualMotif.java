package aetherial.ritual;

/** A power's visual language never introduces ingredients, risk or an entity. */
public enum RitualMotif {
    NONE, FORGE, SURGE, WINGS, STILLNESS, SOUL, VERDANT, FROST, ECHO;

    public static RitualMotif forEnchantment(String id) {
        return switch (id) {
            case "aetherial:auto_smelt", "aetherial:cinderline", "minecraft:fire_aspect", "minecraft:flame" -> FORGE;
            case "aetherial:arcing", "minecraft:channeling" -> SURGE;
            case "aetherial:phantom_mantle" -> WINGS;
            case "aetherial:stasis", "aetherial:suspend", "aetherial:grounding" -> STILLNESS;
            case "aetherial:soulbound", "aetherial:siphon", "minecraft:soul_speed" -> SOUL;
            case "aetherial:renewal", "aetherial:harvester", "aetherial:replanter", "minecraft:mending" -> VERDANT;
            case "minecraft:frost_walker" -> FROST;
            case "aetherial:echo" -> ECHO;
            default -> NONE;
        };
    }
}
