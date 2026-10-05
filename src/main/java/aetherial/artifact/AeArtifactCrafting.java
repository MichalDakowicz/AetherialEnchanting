package aetherial.artifact;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import aetherial.block.AltarBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.structure.AltarScan;
import aetherial.structure.ComponentRole;

/** Eight optional crafts performed only from physical altar pedestals. */
public final class AeArtifactCrafting {
    public record Ingredient(Supplier<Item> provider, int count) {
        public Ingredient(Item item, int count) {
            this(() -> item, count);
        }

        public Item item() {
            return this.provider.get();
        }
    }
    public record Recipe(String id, List<Ingredient> ingredients) {}
    public record Result(boolean succeeded, ItemStack output) {}

    private static final Map<String, Recipe> RECIPES = new LinkedHashMap<>();

    static {
        add("hunters_prism", new Ingredient(() -> AeArtifacts.item("seekers_eye"), 1),
            new Ingredient(Items.SPYGLASS, 1), new Ingredient(Items.AMETHYST_SHARD, 2));
        add("soul_anchor", new Ingredient(Items.TOTEM_OF_UNDYING, 1), new Ingredient(Items.ECHO_SHARD, 1),
            new Ingredient(Items.SOUL_SAND, 4));
        add("essence_vessel", new Ingredient(Items.HEART_OF_THE_SEA, 1), new Ingredient(Items.GHAST_TEAR, 1),
            new Ingredient(Items.AMETHYST_SHARD, 4));
        add("verdant_spindle", new Ingredient(() -> AeArtifacts.item("heartwood_resin"), 1),
            new Ingredient(Items.AMETHYST_SHARD, 2), new Ingredient(Items.GOLD_INGOT, 2));
        add("crimson_chalice", new Ingredient(Items.GHAST_TEAR, 1), new Ingredient(Items.GOLD_INGOT, 2),
            new Ingredient(Items.NETHER_WART, 4));
        add("stormglass", new Ingredient(() -> AeArtifacts.item("storm_plume"), 1),
            new Ingredient(Items.GLASS, 2), new Ingredient(Items.AMETHYST_SHARD, 2));
        add("echo_bell", new Ingredient(Items.ECHO_SHARD, 1), new Ingredient(Items.BELL, 1),
            new Ingredient(Items.AMETHYST_SHARD, 2));
        add("clockwork_scarab", new Ingredient(Items.BREEZE_ROD, 1), new Ingredient(Items.COPPER_INGOT, 4),
            new Ingredient(Items.REDSTONE, 4));
    }

    private AeArtifactCrafting() {}

    private static void add(String id, Ingredient... ingredients) {
        RECIPES.put(id, new Recipe(id, List.of(ingredients)));
    }

    public static List<Recipe> recipes() {
        return List.copyOf(RECIPES.values());
    }

    public static Result craft(ServerLevel level, AltarBlockEntity altar, String recipeId) {
        return craft(level, altar, recipeId, false);
    }

    public static Result craft(ServerLevel level, AltarBlockEntity altar, String recipeId, boolean free) {
        Recipe recipe = RECIPES.get(recipeId);
        if (recipe == null || level.getBlockEntity(altar.getBlockPos()) != altar) {
            return new Result(false, ItemStack.EMPTY);
        }
        List<PedestalBlockEntity> pedestals = new ArrayList<>();
        for (BlockPos pos : AltarScan.componentsOf(level, altar.getBlockPos(), ComponentRole.PEDESTAL)) {
            if (level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal) pedestals.add(pedestal);
        }
        if (free) return new Result(!pedestals.isEmpty(),
            pedestals.isEmpty() ? ItemStack.EMPTY : new ItemStack(AeArtifacts.item(recipeId)));
        Map<PedestalBlockEntity, Integer> payment = new LinkedHashMap<>();
        for (Ingredient ingredient : recipe.ingredients()) {
            int remaining = ingredient.count();
            for (PedestalBlockEntity pedestal : pedestals) {
                if (!pedestal.offering().is(ingredient.item())) continue;
                int available = pedestal.offering().getCount() - payment.getOrDefault(pedestal, 0);
                int take = Math.min(remaining, available);
                if (take > 0) payment.merge(pedestal, take, Integer::sum);
                remaining -= take;
                if (remaining == 0) break;
            }
            if (remaining != 0) return new Result(false, ItemStack.EMPTY);
        }
        // All reads and writes occur on the server thread. Complete preflight means an absent ingredient
        // cannot consume any other offering, including when several recipe lines share one pedestal.
        for (Map.Entry<PedestalBlockEntity, Integer> entry : payment.entrySet()) {
            entry.getKey().consume(entry.getValue());
        }
        return new Result(true, new ItemStack(AeArtifacts.item(recipeId)));
    }
}
