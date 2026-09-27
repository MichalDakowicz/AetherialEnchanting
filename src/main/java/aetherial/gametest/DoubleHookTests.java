package aetherial.gametest;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;

public final class DoubleHookTests {
    private static final Set<Item> LAVA_LOOT = Set.of(Items.QUARTZ, Items.GOLD_NUGGET, Items.NETHER_WART,
        Items.MAGMA_CREAM, Items.OBSIDIAN, Items.BLAZE_ROD, Items.ANCIENT_DEBRIS);

    private DoubleHookTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "double_hook_chance_and_lava_table", DoubleHookTests::catches);
    }

    private static void catches(GameTestHelper helper) {
        Holder<Enchantment> doubleHook = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.DOUBLE_HOOK);
        if (doubleHook.value().getMaxLevel() != 3
            || !new ItemStack(Items.FISHING_ROD).supportsEnchantment(doubleHook)
            || !doubleHook.value().matchingSlot(EquipmentSlot.MAINHAND)) {
            helper.fail(Component.literal("Double Hook definition is not three-level fishing rod enchantment"));
        }

        helper.setBlock(new BlockPos(0, 0, 0), Blocks.WATER);
        Player angler = helper.makeMockServerPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 0));
        angler.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);

        long belowTen = seedFor(0.01F, 0.09F);
        long betweenTenAndTwenty = seedFor(0.11F, 0.19F);
        long betweenTwentyAndThirty = seedFor(0.21F, 0.29F);
        long aboveThirty = seedFor(0.31F, 0.50F);
        assertCatchCount(helper, angler, doubleHook, 0, belowTen, 1);
        assertCatchCount(helper, angler, doubleHook, 1, belowTen, 2);
        assertCatchCount(helper, angler, doubleHook, 1, betweenTenAndTwenty, 1);
        assertCatchCount(helper, angler, doubleHook, 2, betweenTenAndTwenty, 2);
        assertCatchCount(helper, angler, doubleHook, 2, betweenTwentyAndThirty, 1);
        assertCatchCount(helper, angler, doubleHook, 3, betweenTwentyAndThirty, 2);
        assertCatchCount(helper, angler, doubleHook, 3, aboveThirty, 1);

        helper.setBlock(new BlockPos(0, 0, 0), Blocks.LAVA);
        ItemStack lavaRod = new ItemStack(Items.FISHING_ROD);
        lavaRod.enchant(doubleHook, 3);
        lavaRod.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.CINDERLINE), 1);
        List<ItemStack> lavaDrops = fish(helper, angler, lavaRod, belowTen);
        if (lavaDrops.size() != 2 || lavaDrops.stream().anyMatch(stack -> !LAVA_LOOT.contains(stack.getItem()))) {
            helper.fail(Component.literal("Double Hook did not reroll Cinderline lava loot"));
        }
        helper.succeed();
    }

    private static void assertCatchCount(GameTestHelper helper, Player angler, Holder<Enchantment> enchantment,
                                         int level, long seed, int expected) {
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        if (level > 0) {
            rod.enchant(enchantment, level);
        }
        int actual = fish(helper, angler, rod, seed).size();
        if (actual != expected) {
            helper.fail(Component.literal("Double Hook level " + level + " yielded " + actual
                + " catches; expected " + expected));
        }
    }

    private static List<ItemStack> fish(GameTestHelper helper, Player angler, ItemStack rod, long seed) {
        angler.setItemInHand(InteractionHand.MAIN_HAND, rod);
        ((FishingRodItem) rod.getItem()).use(helper.getLevel(), angler, InteractionHand.MAIN_HAND);
        FishingHook hook = angler.fishing;
        if (hook == null) {
            helper.fail(Component.literal("Double Hook cast did not spawn bobber"));
        }
        BlockPos fluid = helper.absolutePos(new BlockPos(0, 0, 0));
        hook.setPos(fluid.getX() + 0.5, fluid.getY() + 0.2, fluid.getZ() + 0.5);
        setNibble(helper, hook);
        hook.getRandom().setSeed(seed);
        hook.retrieve(rod);
        List<ItemEntity> entities = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(fluid).inflate(2.0));
        if (helper.getLevel().getFluidState(fluid).is(net.minecraft.tags.FluidTags.LAVA)) {
            double surface = fluid.getY()
                + helper.getLevel().getFluidState(fluid).getHeight(helper.getLevel(), fluid);
            if (entities.stream().anyMatch(entity -> entity.getY() < surface + 0.19)) {
                helper.fail(Component.literal("Double Hook lava catch spawned inside lava"));
            }
        }
        List<ItemStack> catches = new ArrayList<>();
        for (ItemEntity entity : entities) {
            catches.add(entity.getItem().copy());
            entity.discard();
        }
        return catches;
    }

    private static void setNibble(GameTestHelper helper, FishingHook hook) {
        try {
            Field field = FishingHook.class.getDeclaredField("nibble");
            field.setAccessible(true);
            field.setInt(hook, 3);
        } catch (ReflectiveOperationException error) {
            helper.fail(Component.literal("Could not force fishing bite: " + error));
        }
    }

    private static long seedFor(float lower, float upper) {
        for (long seed = 0; seed < 100_000; seed++) {
            float roll = RandomSource.create(seed).nextFloat();
            if (roll >= lower && roll < upper) {
                return seed;
            }
        }
        throw new IllegalStateException("No random seed produced a roll in " + lower + ".." + upper);
    }
}
