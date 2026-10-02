package aetherial.artifact;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Physical artifacts and rare ingredients. Stable paths are shared by gates, loot and the altar. */
public final class AeArtifacts {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("aetherial");
    public static final List<String> FINALS = List.of(
        "skybound_heart", "still_hourglass", "hunters_prism", "soul_anchor", "rebound_core",
        "essence_vessel", "nullstone", "deepcore_geode", "verdant_spindle", "crimson_chalice",
        "forked_stormstone", "usurpers_coin", "stormglass", "rift_pearl", "echo_bell",
        "horizon_dial", "clockwork_scarab", "emberheart", "abyssal_iris", "furnace_ember");
    public static final List<String> INGREDIENTS = List.of("seekers_eye", "heartwood_resin", "storm_plume");
    private static final Map<String, DeferredItem<Item>> BY_PATH = new LinkedHashMap<>();

    static {
        for (String path : FINALS) BY_PATH.put(path, ITEMS.registerSimpleItem(path));
        for (String path : INGREDIENTS) BY_PATH.put(path, ITEMS.registerSimpleItem(path));
    }

    private AeArtifacts() {}

    public static DeferredItem<Item> holder(String path) {
        DeferredItem<Item> holder = BY_PATH.get(path);
        if (holder == null) throw new IllegalArgumentException("Unknown Aetherial artifact: " + path);
        return holder;
    }

    public static Item item(String path) {
        return holder(path).get();
    }
}
