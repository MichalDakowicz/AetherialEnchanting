package aetherial.client.screen;

import aetherial.enchant.BacklashAction;
import aetherial.enchant.BacklashFlavour;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Missing text would turn a mandatory warning into a raw translation key, so coverage is a build check. */
class LookupCopyTest {
    @Test
    void everyDangerousEnchantmentAndTriggerHasReadableCopy() throws Exception {
        String language = Files.readString(Path.of("src/main/resources/assets/aetherial/lang/en_us.json"));
        for (String id : BacklashFlavour.covered()) {
            assertTrue(language.contains("\"enchantment." + id.replace(':', '.') + ".desc\""), id);
            var effect = BacklashFlavour.forEnchantment(id).orElseThrow();
            String consequence = effect.flavour().name().toLowerCase(Locale.ROOT);
            if (effect.appliesTo(BacklashAction.BLOCK_BREAK)
                    && (effect.flavour() == BacklashFlavour.CONSUME_DROP
                        || effect.flavour() == BacklashFlavour.MINING_FATIGUE)) {
                consequence = "mining_slip";
            }
            if (effect.flavour() == BacklashFlavour.MINING_FATIGUE) consequence = "efficiency_slip";
            assertTrue(language.contains("\"gui.aetherial.lookup.consequence." + consequence + "\""), id);
        }
        for (BacklashAction action : BacklashAction.values()) {
            assertTrue(language.contains("\"gui.aetherial.lookup.action." + action.name().toLowerCase(Locale.ROOT) + "\""));
        }
        try (var files = Files.list(Path.of("src/generated/server/data/aetherial/enchantment"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                String name = file.getFileName().toString().replace(".json", "");
                assertTrue(language.contains("\"enchantment.aetherial." + name + ".desc\""), name);
            }
        }
    }
}
