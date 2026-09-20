package aetherial.data;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Data generation entry point.
 *
 * <p>Split across the two events on purpose: models and blockstates are client assets and must never be reached
 * from a dedicated server's classpath, so they are registered only under {@link GatherDataEvent.Client}. Tags,
 * recipes and loot are server data.
 *
 * <p>Run with {@code gradlew runData runServerData} — <b>both</b>. The MDK ships only the client run, and with
 * the server one missing half the providers never fire, silently: the log simply lists fewer providers.
 *
 * <p>Output lands in {@code src/generated/client} and {@code src/generated/server}, which are separate source
 * roots because each run deletes anything under its own output that it did not produce this time. Generated
 * files are committed and reviewable rather than rebuilt silently at package time.
 *
 * <p><b>Never run datagen with a dev client open</b> (C:\mc\CLAUDE.md): the client ends up with new generated
 * data and old compiled classes, and the first symptom is blocks that cannot be mined.
 */
public final class AeDataGeneration {
    private AeDataGeneration() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(AeDataGeneration::onGatherClientData);
        modBus.addListener(AeDataGeneration::onGatherServerData);
    }

    private static void onGatherClientData(GatherDataEvent.Client event) {
        event.createProvider(AeModels::new);
    }

    private static void onGatherServerData(GatherDataEvent.Server event) {
        // Nothing yet. Tags, recipes and loot are created here; the enchantment definitions themselves are
        // datapack registry entries, so when they arrive they are generated on this side too rather than
        // written by hand.
    }
}
