package aetherial.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import aetherial.AetherialEnchanting;
import aetherial.enchant.EnchantmentBacklash;
import aetherial.enchant.EnchantmentCeiling;
import aetherial.enchant.EnchantmentCoexistence;
import aetherial.enchant.EnchantmentWidening;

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

    /**
     * Per-enchantment widenings: the items the altar may place an enchantment on beyond vanilla's own list.
     *
     * <p>Same keying as the ceilings — the entry's id is the enchantment's id — and deliberately a separate
     * registry, because widening and extending are independent decisions about the same enchantment.
     */
    public static final ResourceKey<Registry<EnchantmentWidening>> ENCHANTMENT_WIDENING =
        ResourceKey.createRegistryKey(AetherialEnchanting.id("enchantment_widening"));

    /**
     * Per-enchantment pardons from vanilla's {@code exclusive_set}: which otherwise-incompatible enchantments
     * the altar may place alongside this one.
     *
     * <p>Third registry rather than a field on either of the others, for the same reason they are separate —
     * extending, widening and reconciling are three independent decisions about one enchantment.
     */
    public static final ResourceKey<Registry<EnchantmentCoexistence>> ENCHANTMENT_COEXISTENCE =
        ResourceKey.createRegistryKey(AetherialEnchanting.id("enchantment_coexistence"));

    /**
     * Per-enchantment backlash timing: whether an enchantment is dangerous from level one, or only above its
     * vanilla cap.
     *
     * <p>Fourth registry on the same principle as the third — extending, widening, reconciling and endangering
     * are independent decisions about one enchantment. {@link EnchantmentBacklash} carries the longer form of
     * why this is not a field on the ceiling record, which is where an earlier note said it would live.
     */
    public static final ResourceKey<Registry<EnchantmentBacklash>> ENCHANTMENT_BACKLASH =
        ResourceKey.createRegistryKey(AetherialEnchanting.id("enchantment_backlash"));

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
        event.dataPackRegistry(ENCHANTMENT_WIDENING, EnchantmentWidening.CODEC, EnchantmentWidening.CODEC);
        event.dataPackRegistry(ENCHANTMENT_COEXISTENCE, EnchantmentCoexistence.CODEC, EnchantmentCoexistence.CODEC);
        event.dataPackRegistry(ENCHANTMENT_BACKLASH, EnchantmentBacklash.CODEC, EnchantmentBacklash.CODEC);
    }
}
