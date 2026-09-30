package aetherial.enchant;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Which sapling a tree grows from, read off what its leaves drop.
 *
 * <p>The user's rule (Cellar {@code 39e23b12}): "check by leaf drop". A log says nothing about its species that
 * a table would not have to be written for, while a leaf's loot table already names the sapling, and a modded
 * tree whose leaves drop its own sapling is covered without this mod hearing of it.
 *
 * <p><b>The loot table is rolled with a random source that always rolls its lowest value.</b> A leaf's sapling is
 * a five per cent chance (two and a half for jungle), so asking for drops at random would need a few hundred
 * rolls to be sure of seeing one, and there is no public way into a table's entries to read the item off
 * directly — pools and entries are private. A source that answers zero to every ask makes every chance pass, so
 * one roll exposes the ordinary sapling branch, identified by {@code #minecraft:saplings}. Custom tables with
 * other conditions can still return no sapling; this is not a full enumeration of a loot table. Rolled
 * with no tool, so the branch taken is the ordinary one and not the silk-touch or shears one that returns the
 * leaf block itself.
 *
 * <p><b>Mangrove is the exception the user named:</b> its saplings grow on the leaves rather than dropping from
 * them, so its leaves' table has none and the propagule is named directly.
 */
public final class AeTreeSapling {
    private AeTreeSapling() {}

    /** The sapling item a tree with these leaves grows from, or empty when nothing about them says. */
    public static Optional<Item> forLeaves(ServerLevel level, BlockPos pos, BlockState leaves) {
        if (leaves.is(Blocks.MANGROVE_LEAVES)) {
            return Optional.of(Items.MANGROVE_PROPAGULE);
        }

        Optional<ResourceKey<LootTable>> key = leaves.getBlock().getLootTable();
        if (key.isEmpty()) {
            return Optional.empty();
        }

        LootTable table = level.getServer().reloadableRegistries().getLootTable(key.get());
        LootParams params = new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
            .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
            .withParameter(LootContextParams.BLOCK_STATE, leaves)
            .create(LootContextParamSets.BLOCK);

        for (ItemStack drop : table.getRandomItems(params, new LowestRoll())) {
            if (drop.is(ItemTags.SAPLINGS)) {
                return Optional.of(drop.getItem());
            }
        }
        return Optional.empty();
    }

    /**
     * A random source whose every answer is the lowest it can give.
     *
     * <p>{@code next(bits)} is the one method every other draw is built from, so returning zero there is
     * enough for the floats, ints, longs and booleans a loot table asks for; {@code nextGaussian} is overridden
     * because its polar method loops until it finds a nonzero sample, which zero would never give.
     */
    private static final class LowestRoll extends LegacyRandomSource {
        LowestRoll() {
            super(0L);
        }

        @Override
        public int next(int bits) {
            return 0;
        }

        @Override
        public double nextGaussian() {
            return 0.0;
        }

        @Override
        public RandomSource fork() {
            return new LowestRoll();
        }
    }
}
