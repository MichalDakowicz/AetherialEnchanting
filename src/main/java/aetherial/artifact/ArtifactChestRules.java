package aetherial.artifact;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

/** Each named chest table receives one independent draw per listed reward at loot generation. */
public final class ArtifactChestRules {
    public record Chance(String reward, double probability) {}

    private ArtifactChestRules() {}

    public static List<Chance> entries(String table) {
        return switch (table) {
            case "chests/buried_treasure" -> List.of(
                new Chance("essence_vessel", .08), new Chance("rune:renewal", .005));
            case "chests/woodland_mansion" -> List.of(
                new Chance("verdant_spindle", .08), new Chance("crimson_chalice", .08),
                new Chance("rune:soulbound", .005));
            case "chests/ancient_city" -> List.of(new Chance("rune:stasis", .005));
            case "chests/end_city_treasure" -> List.of(
                new Chance("rune:phantom_mantle", .005), new Chance("rune:aim_assist", .005));
            case "chests/stronghold_library" -> List.of(new Chance("horizon_dial", .06));
            default -> table.startsWith("chests/trial_chambers/")
                ? List.of(new Chance("clockwork_scarab", .08)) : List.of();
        };
    }

    public static List<String> roll(String table, DoubleSupplier random) {
        List<String> won = new ArrayList<>();
        for (Chance entry : entries(table)) {
            if (random.getAsDouble() < entry.probability()) won.add(entry.reward());
        }
        return List.copyOf(won);
    }
}
