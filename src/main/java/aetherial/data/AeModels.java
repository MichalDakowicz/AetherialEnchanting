package aetherial.data;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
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
        createTamedFire(blockModels);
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

    private static void createTamedFire(BlockModelGenerators models) {
        var noSides = BlockModelGenerators.condition()
            .term(BlockStateProperties.NORTH, false)
            .term(BlockStateProperties.EAST, false)
            .term(BlockStateProperties.SOUTH, false)
            .term(BlockStateProperties.WEST, false)
            .term(BlockStateProperties.UP, false);
        var floor = fireVariants("fire_floor0", "fire_floor1");
        var side = fireVariants("fire_side0", "fire_side1", "fire_side_alt0", "fire_side_alt1");
        var top = fireVariants("fire_up0", "fire_up1", "fire_up_alt0", "fire_up_alt1");
        var north = BlockModelGenerators.or(BlockModelGenerators.condition(BlockStateProperties.NORTH, true), noSides);
        var east = BlockModelGenerators.or(BlockModelGenerators.condition(BlockStateProperties.EAST, true), noSides);
        var south = BlockModelGenerators.or(BlockModelGenerators.condition(BlockStateProperties.SOUTH, true), noSides);
        var west = BlockModelGenerators.or(BlockModelGenerators.condition(BlockStateProperties.WEST, true), noSides);
        // References reuse Minecraft's animated fire sprites and exact floor/side/top silhouettes. A new
        // bitmap would add an unnecessary visual distinction to a behavioral enchantment.
        models.blockStateOutput.accept(MultiPartGenerator.multiPart(AeBlocks.TAMED_FIRE.get())
            .with(noSides, floor)
            .with(north, side)
            .with(east, side.with(BlockModelGenerators.Y_ROT_90))
            .with(south, side.with(BlockModelGenerators.Y_ROT_180))
            .with(west, side.with(BlockModelGenerators.Y_ROT_270))
            .with(BlockModelGenerators.condition().term(BlockStateProperties.UP, true), top));
    }

    private static MultiVariant fireVariants(String... names) {
        return BlockModelGenerators.variants(java.util.Arrays.stream(names)
            .map(name -> BlockModelGenerators.plainModel(net.minecraft.resources.Identifier.withDefaultNamespace("block/" + name)))
            .toArray(net.minecraft.client.renderer.block.dispatch.Variant[]::new));
    }
}
