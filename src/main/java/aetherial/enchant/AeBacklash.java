package aetherial.enchant;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.enchantment.Enchantment;
import aetherial.registry.AeDataRegistries;

/**
 * Reads an enchantment's declared backlash timing out of the datapack registry.
 *
 * <p>Shaped exactly like {@link AeCeilings}, and for the same reasons: this is the only class that knows the
 * registry exists, nothing is cached because datapack registries are rebuilt on {@code /reload} and differ
 * between the two copies in a singleplayer JVM, and either logical side may ask because the registry is synced.
 */
public final class AeBacklash {
    private AeBacklash() {}

    /**
     * The effective timing for this enchantment: the declared one where a datapack gives it, and otherwise
     * {@link BacklashTiming#DEFAULT}.
     *
     * <p>Defaulting rather than reporting absence is right here in a way it is not for the ceilings. A ceiling
     * has two distinguishable absences the GUI needs to tell apart; a timing has one sensible reading of
     * silence — the mod's ordinary rule, that borrowed levels are what cost you — and no surface has a reason
     * to say "nobody declared this" out loud.
     */
    public static BacklashTiming timingFor(RegistryAccess access, Holder<Enchantment> enchantment) {
        return declaredFor(access, enchantment).orElse(BacklashTiming.DEFAULT);
    }

    /** The raw declared timing, or empty when no datapack declares one. Kept for datapack-facing diagnostics. */
    public static Optional<BacklashTiming> declaredFor(RegistryAccess access, Holder<Enchantment> enchantment) {
        return access.<EnchantmentBacklash>lookup(AeDataRegistries.ENCHANTMENT_BACKLASH)
            .flatMap(registry -> lookUp(registry, enchantment))
            .map(EnchantmentBacklash::timing);
    }

    private static Optional<EnchantmentBacklash> lookUp(Registry<EnchantmentBacklash> registry,
                                                        Holder<Enchantment> enchantment) {
        // As in AeCeilings: an unregistered holder has no id to key on, which is not an error -- it happens for
        // an enchantment built in memory by a test or another mod -- and "nothing declared" is the honest answer.
        return enchantment.unwrapKey().flatMap(key -> registry.getOptional(key.identifier()));
    }

    /**
     * Whether this enchantment, at this level on an item, is one that can backlash.
     *
     * <p>The question every consumer actually has, answered in one call so none of them has to pair a timing
     * with a vanilla maximum itself and risk pairing it with the declared ceiling instead — which would be a
     * silent wrong answer rather than a compile error, since both are {@code int}.
     */
    public static boolean canBacklash(RegistryAccess access, Holder<Enchantment> enchantment, int level) {
        // A Standard mod enchantment stays safe even if a datapack gives it an extended ceiling.
        // Vanilla over-cap powers keep their existing independent instability rule.
        if (enchantment.unwrapKey().map(key -> key.identifier().getNamespace().equals("aetherial"))
                .orElse(false) && !AeEnchantmentProfile.isAetherial(enchantment)) {
            return false;
        }
        return timingFor(access, enchantment).canBacklash(level, enchantment.value().getMaxLevel());
    }
}
