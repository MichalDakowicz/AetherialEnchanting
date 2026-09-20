package aetherial.enchant;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.enchantment.Enchantment;
import aetherial.registry.AeDataRegistries;

/**
 * Answers whether the altar may put two enchantments on the same item.
 *
 * <p>Vanilla's answer is {@link Enchantment#areCompatible}; this widens it by the pardons a datapack declares.
 * The altar is expected to have earned the capability from its structure before asking — that gating lives with
 * the altar, not here, because this class answers "is this pair permitted at all", not "is this altar allowed
 * to do it yet".
 *
 * <p>Nothing is cached, for the reason given on {@link AeCeilings}.
 */
public final class AeCoexistence {
    private AeCoexistence() {}

    /**
     * Whether {@code a} and {@code b} may sit on one item.
     *
     * <p>An enchantment is never compatible with itself — that case is a level change, not a combination, and
     * letting it through here would let a caller "combine" Sharpness with Sharpness and mean nothing by it.
     * {@link Enchantment#areCompatible} already rejects it and the pardon path deliberately does not revive it.
     */
    public static boolean canCoexist(RegistryAccess access, Holder<Enchantment> a, Holder<Enchantment> b) {
        if (a.equals(b)) {
            return false;
        }

        return Enchantment.areCompatible(a, b) || isPardoned(access, a, b);
    }

    /**
     * Whether a datapack has pardoned this pair, in either direction.
     *
     * <p>Checked both ways to match {@code areCompatible}, which tests both enchantments' exclusive sets. One
     * file saying "Infinity may sit with Mending" is therefore the whole declaration; a second file saying the
     * reverse is allowed but redundant.
     */
    public static boolean isPardoned(RegistryAccess access, Holder<Enchantment> a, Holder<Enchantment> b) {
        return names(access, a, b) || names(access, b, a);
    }

    private static boolean names(RegistryAccess access, Holder<Enchantment> subject, Holder<Enchantment> other) {
        return pardonFor(access, subject).map(pardon -> pardon.with().contains(other)).orElse(false);
    }

    private static Optional<EnchantmentCoexistence> pardonFor(RegistryAccess access, Holder<Enchantment> enchantment) {
        return access.<EnchantmentCoexistence>lookup(AeDataRegistries.ENCHANTMENT_COEXISTENCE)
            .flatMap(registry -> lookUp(registry, enchantment));
    }

    private static Optional<EnchantmentCoexistence> lookUp(Registry<EnchantmentCoexistence> registry,
                                                           Holder<Enchantment> enchantment) {
        // As in AeCeilings: an unregistered holder has no id to key on, and "no pardon declared" is the honest
        // answer rather than a thrown exception.
        return enchantment.unwrapKey().flatMap(key -> registry.getOptional(key.identifier()));
    }
}
