package aetherial.enchant;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.enchantment.Enchantment;
import aetherial.registry.AeDataRegistries;

/**
 * Reads a declared ceiling out of the datapack registry.
 *
 * <p>This is the only place that knows the registry exists; everything else asks in terms of an enchantment
 * and gets a number. Callers on either logical side may use it, because the registry is synced.
 *
 * <p><b>Nothing is cached.</b> The obvious optimisation — a {@code Map<Holder<Enchantment>, Integer>} built
 * once — was rejected for its lifetime, not its cost: datapack registries are rebuilt on {@code /reload} and
 * differ between the client's copy and the server's in a singleplayer JVM, so a static cache is two correctness
 * bugs waiting for a test report nobody will connect to it. Keying entries by enchantment id already makes
 * every lookup a map hit rather than a scan, which is why there is nothing left worth caching.
 */
public final class AeCeilings {
    private AeCeilings() {}

    /**
     * The effective ceiling for this enchantment: its declared one where a datapack gives it, and otherwise its
     * vanilla maximum, which reads as "this enchantment is not extendable".
     *
     * <p>Absent-means-unextendable is the safe default in both directions. An enchantment nobody has declared a
     * ceiling for behaves exactly as it does in vanilla, so a half-written datapack cannot hand out levels that
     * were never designed, and this mod's presence changes nothing it was not asked to change.
     */
    public static int ceilingFor(RegistryAccess access, Holder<Enchantment> enchantment) {
        int vanillaMax = enchantment.value().getMaxLevel();
        return OverCap.clampCeiling(declaredFor(access, enchantment).orElse(vanillaMax), vanillaMax);
    }

    /**
     * The raw declared ceiling, before clamping, or empty when no datapack declares one.
     *
     * <p>Distinct from {@link #ceilingFor} on purpose: "no ceiling was declared" and "a ceiling equal to the
     * vanilla maximum was declared" are the same number but not the same fact, and the GUI panel that explains
     * what an altar can do needs to tell a player which one they are looking at.
     */
    public static Optional<Integer> declaredFor(RegistryAccess access, Holder<Enchantment> enchantment) {
        return access.<EnchantmentCeiling>lookup(AeDataRegistries.ENCHANTMENT_CEILING)
            .flatMap(registry -> lookUp(registry, enchantment))
            .map(EnchantmentCeiling::ceiling);
    }

    private static Optional<EnchantmentCeiling> lookUp(Registry<EnchantmentCeiling> registry,
                                                       Holder<Enchantment> enchantment) {
        // An unregistered holder has no id to key on. That is not an error worth throwing over -- it happens
        // for an enchantment built in memory by a test or another mod -- and the honest answer is "no ceiling
        // declared", which is what an empty Optional says.
        return enchantment.unwrapKey().flatMap(key -> registry.getOptional(key.identifier()));
    }

    /** Whether the altar would raise this enchantment on an item currently holding it at {@code level}. */
    public static boolean isAltarEligible(RegistryAccess access, Holder<Enchantment> enchantment, int level) {
        return OverCap.isAltarEligible(level, enchantment.value().getMaxLevel(), ceilingFor(access, enchantment));
    }
}
