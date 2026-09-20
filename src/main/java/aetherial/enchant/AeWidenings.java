package aetherial.enchant;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import aetherial.registry.AeDataRegistries;

/**
 * Answers whether the altar may place a given enchantment on a given item.
 *
 * <p>The answer is "yes if vanilla already allows it, or if this mod has declared a widening that names the
 * item". Nothing else: there is no inferred rule, by design — see {@link EnchantmentWidening} for why an
 * automatic one cannot be written.
 *
 * <p>Nothing is cached, for the reason given on {@link AeCeilings}.
 */
public final class AeWidenings {
    private AeWidenings() {}

    /**
     * Whether the altar may place {@code enchantment} on {@code stack}.
     *
     * <p><b>This is the altar's rule, not vanilla's.</b> The anvil and the enchanting table go on refusing
     * everything they refused before; this mod adds no vanilla-path permission and takes none away. The
     * difference is that writing the enchantment component is not a generation path, so nothing in the game
     * consults {@code supported_items} once the enchantment is on the item (§39 of the workspace API notes).
     */
    public static boolean canPlace(RegistryAccess access, Holder<Enchantment> enchantment, ItemStack stack) {
        return stack.supportsEnchantment(enchantment) || isWidenedOnto(access, enchantment, stack);
    }

    /** Whether a declared widening names this item — that is, whether this pairing is one the mod added. */
    public static boolean isWidenedOnto(RegistryAccess access, Holder<Enchantment> enchantment, ItemStack stack) {
        return wideningFor(access, enchantment)
            .map(widening -> widening.items().contains(stack.typeHolder()))
            .orElse(false);
    }

    private static Optional<EnchantmentWidening> wideningFor(RegistryAccess access, Holder<Enchantment> enchantment) {
        return access.<EnchantmentWidening>lookup(AeDataRegistries.ENCHANTMENT_WIDENING)
            .flatMap(registry -> lookUp(registry, enchantment));
    }

    private static Optional<EnchantmentWidening> lookUp(Registry<EnchantmentWidening> registry,
                                                        Holder<Enchantment> enchantment) {
        // As in AeCeilings: an unregistered holder has no id to key on, and "no widening declared" is the
        // honest answer rather than a thrown exception.
        return enchantment.unwrapKey().flatMap(key -> registry.getOptional(key.identifier()));
    }
}
