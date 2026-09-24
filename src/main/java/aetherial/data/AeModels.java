package aetherial.data;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Items;
import aetherial.AetherialEnchanting;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeItems;

/**
 * Blockstates and item models.
 *
 * <p><b>Every block here is a {@code cube_all} placeholder against a texture that does not exist</b>, so the
 * dev client renders the whole roster as missing-texture blocks. That is the honest state rather than an
 * oversight: none of these blocks wants to be a full cube — a pedestal, a brazier and an obelisk are three
 * different silhouettes — and their shapes are a design decision nobody has made. A placeholder that is
 * obviously a placeholder is better than a plausible cube that quietly becomes the final model because it
 * looked finished enough.
 *
 * <p>Generating them anyway is still worth it: it keeps every block reachable in a creative tab and in a world
 * from the moment it is registered, which is what makes the next decision about them testable.
 */
public class AeModels extends ModelProvider {
    public AeModels(PackOutput output) {
        super(output, AetherialEnchanting.MOD_ID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        blockModels.createTrivialCube(AeBlocks.ALTAR.get());
        blockModels.createTrivialCube(AeBlocks.RITUAL_STORAGE.get());
        AeBlocks.BY_ROLE.values().forEach(block -> blockModels.createTrivialCube(block.get()));
        blockModels.createTrivialCube(AeBlocks.BOOK_STORAGE.get());
        itemModels.generateFlatItem(AeItems.AETHERIAL_TOME.get(), ModelTemplates.FLAT_ITEM);

        // Both borrow a vanilla texture until they have art of their own. Generated rather than hand-written,
        // because ModelProvider refuses to finish with a registered item it has no definition for -- which is
        // how two hand-written JSONs broke the whole client half of runData.
        itemModels.generateFlatItem(AeItems.ESSENCE_BOTTLE.get(), Items.EXPERIENCE_BOTTLE, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(AeItems.GUIDEBOOK.get(), Items.BOOK, ModelTemplates.FLAT_ITEM);
    }
}
