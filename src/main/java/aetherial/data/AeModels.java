package aetherial.data;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.data.PackOutput;
import aetherial.AetherialEnchanting;

/**
 * Blockstates and item models.
 *
 * <p>Empty while the mod has no blocks or items. It exists already because the alternative — adding the
 * provider at the same time as the first item — is how a mod ends up with a hand-written model JSON that then
 * never gets regenerated.
 */
public class AeModels extends ModelProvider {
    public AeModels(PackOutput output) {
        super(output, AetherialEnchanting.MOD_ID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        // Nothing registered yet.
    }
}
