package aetherial.data;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import aetherial.AetherialEnchanting;
import aetherial.registry.AeBlockTags;
import aetherial.registry.AeBlocks;
import aetherial.structure.ComponentRole;

/**
 * Block tags: the mod's own component tags, and the vanilla mining tags that decide what breaks these blocks.
 *
 * <p>Each component block goes into the tag named for its role, which is how the structure scan will find it —
 * see {@link AeBlockTags} for why that is a tag rather than an identity check.
 *
 * <p>Getting the mining tags wrong here is the failure the workspace notes warn about from the other side: a
 * block that is in no {@code mineable} tag and requires the correct tool can be broken by nothing at all.
 */
public class AeBlockTagsProvider extends BlockTagsProvider {
    public AeBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, AetherialEnchanting.MOD_ID);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        for (ComponentRole role : ComponentRole.values()) {
            if (role.hasOwnBlock()) {
                tag(AeBlockTags.of(role)).add(key(AeBlocks.BY_ROLE.get(role).get()));
            }
        }

        addAmbienceTier();

        // Stone-family components and the altar: pickaxe, and the tool is required, so a hand-broken one drops
        // nothing. The shelf is the exception -- it is wood, it is the block placed by the wall, and vanilla's
        // own bookshelf asks for an axe without requiring it.
        // Section 9's two mining powers work on ores only. Filled from #c:ores rather than listed, so every
        // modded ore that follows the convention is included without this mod knowing it exists.
        tag(AeBlockTags.ORES).addTag(net.neoforged.neoforge.common.Tags.Blocks.ORES);

        // The lush cave's own plants, which sometimes give up essence when broken -- the user's list.
        tag(AeBlockTags.LUSH_ESSENCE)
                .add(key(Blocks.AZALEA))
                .add(key(Blocks.FLOWERING_AZALEA))
                .add(key(Blocks.SPORE_BLOSSOM));

        // What Replanter and Harvester count as a crop. Explicit rather than #minecraft:crops -- see FARM_CROPS.
        tag(AeBlockTags.FARM_CROPS)
                .add(key(Blocks.WHEAT))
                .add(key(Blocks.CARROTS))
                .add(key(Blocks.POTATOES))
                .add(key(Blocks.BEETROOTS))
                .add(key(Blocks.NETHER_WART))
                .add(key(Blocks.COCOA))
                .add(key(Blocks.SWEET_BERRY_BUSH));

        tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(key(AeBlocks.ALTAR.get()))
                .add(key(AeBlocks.UNBINDING_STONE.get()))
                .add(key(AeBlocks.PEDESTAL.get()))
                .add(key(AeBlocks.BRAZIER.get()))
                .add(key(AeBlocks.WARDING_OBELISK.get()));
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(AeBlocks.RITUAL_STORAGE.get()));
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(AeBlocks.RUNE_INSCRIBER.get()));

        tag(BlockTags.MINEABLE_WITH_AXE)
                .add(key(AeBlocks.SHELF.get()))
                .add(key(AeBlocks.BOOK_STORAGE.get()));

        // Stone tier throughout. These are mid-game blocks by economy rather than by mining gate, and a higher
        // requirement would only mean a player who has earned the recipe cannot pick their own room back up.
        tag(BlockTags.NEEDS_STONE_TOOL)
                .add(key(AeBlocks.ALTAR.get()))
                .add(key(AeBlocks.UNBINDING_STONE.get()))
                .add(key(AeBlocks.PEDESTAL.get()))
                .add(key(AeBlocks.BRAZIER.get()))
                .add(key(AeBlocks.WARDING_OBELISK.get()));
        tag(BlockTags.NEEDS_STONE_TOOL).add(key(AeBlocks.RITUAL_STORAGE.get()));
    }

    /**
     * The cheap tier of section 14: amethyst, candles and lanterns, none of which this mod owns.
     *
     * <p>Amethyst earns its place on flavour — it is already the game's own magical-looking mineral, it is
     * renewable through budding amethyst, and geodes become a reason to go and look for something. Candles and
     * lanterns earn theirs by being what a player decorating a ritual room reaches for anyway.
     *
     * <p><b>The buds are included alongside the cluster.</b> Section 14 says "amethyst clusters", and the three
     * bud stages are that same block growing — a player who walls a geode into their room would find it very
     * strange for the full clusters to count and the buds beside them not to. Membership is cheap to change;
     * what each member is <i>worth</i> is still-open question 15 and is deliberately not decided here.
     *
     * <p>Candles and lanterns go in by vanilla's own tags rather than block by block, so every dyed candle is
     * covered and a future vanilla lantern joins without this file being touched.
     */
    private void addAmbienceTier() {
        tag(AeBlockTags.of(ComponentRole.AMBIENCE))
                .add(key(Blocks.AMETHYST_BLOCK))
                .add(key(Blocks.BUDDING_AMETHYST))
                .add(key(Blocks.AMETHYST_CLUSTER))
                .add(key(Blocks.LARGE_AMETHYST_BUD))
                .add(key(Blocks.MEDIUM_AMETHYST_BUD))
                .add(key(Blocks.SMALL_AMETHYST_BUD))
                .addTag(BlockTags.CANDLES)
                .addTag(BlockTags.LANTERNS)
                // Vanilla's bookshelves, by vanilla's own tag for "adds power to an enchanting table" -- the
                // user's answer: they count toward rituals as ambience, better odds and nothing unlocked, and so
                // they also feed the enchanting page's power at a bookshelf's worth each.
                .addTag(BlockTags.ENCHANTMENT_POWER_PROVIDER);
    }

    /** {@code TagAppender#add} takes a {@code ResourceKey}, not the block — §12 of the workspace API notes. */
    private static net.minecraft.resources.ResourceKey<Block> key(Block block) {
        return block.builtInRegistryHolder().key();
    }
}
