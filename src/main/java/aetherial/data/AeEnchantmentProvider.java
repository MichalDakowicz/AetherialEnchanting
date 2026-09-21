package aetherial.data;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.registries.RegistryPatchGenerator;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;

import aetherial.AetherialEnchanting;
import aetherial.enchant.AeEnchantments;

/**
 * Emits the mod's own enchantment definitions as datapack JSON.
 *
 * <p>Enchantments are a datapack registry at this version, so there is no {@code DeferredRegister} to put
 * them in: they ship as files under {@code data/aetherial/enchantment/}. Generating them rather than writing
 * them by hand is what the placeholder comment in {@link AeDataGeneration} promised, and it buys the one
 * thing hand-written JSON cannot — the item tags and slot groups are resolved against the real registries at
 * generation time, so a typo is a build failure instead of an enchantment that silently goes on nothing.
 *
 * <p>The other three datapack registries this mod declares are still hand-written under
 * {@code src/main/resources}, and deliberately: a ceiling entry is one number, and a provider for it would be
 * more code than the files it emits.
 */
public final class AeEnchantmentProvider {
    private AeEnchantmentProvider() {}

    /** Builds the provider for the server datagen run. */
    public static DatapackBuiltinEntriesProvider create(PackOutput output,
                                                        CompletableFuture<HolderLookup.Provider> registries) {
        RegistrySetBuilder builder = new RegistrySetBuilder()
            .add(Registries.ENCHANTMENT, AeEnchantments::bootstrap);

        return new DatapackBuiltinEntriesProvider(
            output,
            RegistryPatchGenerator.createLookup(registries, builder),
            Set.of(AetherialEnchanting.MOD_ID));
    }
}
