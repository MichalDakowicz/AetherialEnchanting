package aetherial.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import aetherial.AetherialEnchanting;
import aetherial.enchant.EnchantmentCeiling;

/**
 * The mod's datapack registries.
 *
 * <p>Separate from {@link AeRegistries}, which attaches {@code DeferredRegister}s. These are a different
 * mechanism with a different lifetime: their contents come from datapacks at world load and change on
 * {@code /reload}, so nothing may cache a value from one across a reload.
 */
public final class AeDataRegistries {
    /**
     * Per-enchantment ceilings.
     *
     * <p>Entries load from {@code data/<namespace>/aetherial/enchantment_ceiling/<path>.json}, and the entry's
     * id is the id of the enchantment it raises — see {@link EnchantmentCeiling}.
     */
    public static final ResourceKey<Registry<EnchantmentCeiling>> ENCHANTMENT_CEILING =
        ResourceKey.createRegistryKey(AetherialEnchanting.id("enchantment_ceiling"));

    private AeDataRegistries() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(AeDataRegistries::onNewDataPackRegistry);
    }

    private static void onNewDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        // The third argument is the network codec, and passing it is what syncs the registry to clients. It
        // costs a compatibility rule -- a client without this mod can no longer join a server with it -- which
        // is free here, because a client without the mod could not render its enchantments anyway. Leaving it
        // null would mean the tooltip had to guess how far past the cap a level sits, and guess differently
        // from the server.
        event.dataPackRegistry(ENCHANTMENT_CEILING, EnchantmentCeiling.CODEC, EnchantmentCeiling.CODEC);
    }
}
