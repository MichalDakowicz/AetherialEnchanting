package aetherial.enchant;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;

import aetherial.AetherialEnchanting;

/** Hooks shared by the brush animation, block cooldown, and archaeology loot roll. */
public final class AeCurator {
    public static final TagKey<Item> RARE_ARCHAEOLOGY =
        TagKey.create(Registries.ITEM, AetherialEnchanting.id("curator_rare_archaeology"));
    private static final Dice WORLD_DICE = new Dice() {
        @Override public double chance(Level world) { return world.getRandom().nextDouble(); }
        @Override public long seed(Level world) { return world.getRandom().nextLong(); }
    };
    private static volatile Dice dice = WORLD_DICE;

    public interface Dice {
        double chance(Level world);
        long seed(Level world);
    }

    private AeCurator() {}

    /** A scoped deterministic source lets a server gametest falsify the actual archaeology loot hook. */
    public static Dice holdingDice() {
        return dice;
    }

    public static void holdDice(Dice replacement) {
        dice = Objects.requireNonNull(replacement);
    }

    public static int level(Level world, ItemInstance brush) {
        if (!(brush instanceof ItemStack stack)) return 0;
        return AeEnchantmentLevels.of(world, stack, AeEnchantments.CURATOR);
    }

    public static ObjectArrayList<ItemStack> loot(Level world, LootTable table, LootParams params, long originalSeed,
                                                   ItemInstance brush, Supplier<ObjectArrayList<ItemStack>> firstDraw) {
        ObjectArrayList<ItemStack> first = firstDraw.get();
        int level = level(world, brush);
        if (level <= 0) return first;
        Dice currentDice = dice;
        List<ItemStack> chosen = CuratorRules.preferRare(first,
            // A reroll with originalSeed would reproduce the same result; use a fresh seed but keep
            // exactly the same site table and loot context, so no foreign items enter the pool.
            () -> table.getRandomItems(params, currentDice.seed(world)),
            stack -> stack.is(RARE_ARCHAEOLOGY), level, currentDice.chance(world));
        return chosen == first ? first : new ObjectArrayList<>(chosen);
    }
}
