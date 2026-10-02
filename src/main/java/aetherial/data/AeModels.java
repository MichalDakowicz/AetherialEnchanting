package aetherial.data;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.data.PackOutput;
import aetherial.AetherialEnchanting;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeItems;

/**
 * Blockstates and item models.
 *
 * <p>The Python art generator owns the provisional cuboid JSON models under main resources. Non-template
 * references keep datagen from overwriting them with cubes; the provider still validates every registered
 * block and creates the default block-item definitions. Committed assets keep Python out of the game build.
 */
public class AeModels extends ModelProvider {
    public AeModels(PackOutput output) {
        super(output, AetherialEnchanting.MOD_ID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        blockModels.createNonTemplateModelBlock(AeBlocks.ALTAR.get());
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(AeBlocks.RITUAL_STORAGE.get(),
                BlockModelGenerators.plainVariant(ModelLocationUtils.getModelLocation(AeBlocks.RITUAL_STORAGE.get())))
            .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        AeBlocks.BY_ROLE.values().forEach(block -> blockModels.createNonTemplateModelBlock(block.get()));
        blockModels.createNonTemplateModelBlock(AeBlocks.BOOK_STORAGE.get());
        blockModels.createNonTemplateModelBlock(AeBlocks.RUNE_INSCRIBER.get());
        itemModels.generateFlatItem(AeItems.AETHERIAL_TOME.get(), ModelTemplates.FLAT_ITEM);

        itemModels.generateFlatItem(AeItems.ESSENCE_BOTTLE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(AeItems.GUIDEBOOK.get(), ModelTemplates.FLAT_ITEM);
        var runeModel = ModelTemplates.FLAT_ITEM.create(
            net.minecraft.client.data.models.model.ModelLocationUtils.getModelLocation(AeItems.RUNE.get()),
            net.minecraft.client.data.models.model.TextureMapping.layer0(
                new net.minecraft.client.resources.model.sprite.Material(AetherialEnchanting.id("item/rune_base"))),
            itemModels.modelOutput);
        itemModels.itemModelOutput.accept(AeItems.RUNE.get(),
            net.minecraft.client.data.models.model.ItemModelUtils.plainModel(runeModel));
        aetherial.artifact.AeArtifacts.ITEMS.getEntries().forEach(item ->
            itemModels.generateFlatItem(item.get(), ModelTemplates.FLAT_ITEM));
    }
}
