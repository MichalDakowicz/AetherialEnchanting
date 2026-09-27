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
import aetherial.enchant.AeDoubleHook;
import aetherial.enchant.AeFishingHook;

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
        assertCatchCount(helper, angler, doubleHook, 0, belowTen, false, 1);
        assertCatchCount(helper, angler, doubleHook, 1, belowTen, true, 2);
        assertCatchCount(helper, angler, doubleHook, 1, betweenTenAndTwenty, false, 1);
        assertCatchCount(helper, angler, doubleHook, 2, betweenTenAndTwenty, true, 2);
        assertCatchCount(helper, angler, doubleHook, 2, betweenTwentyAndThirty, false, 1);
        assertCatchCount(helper, angler, doubleHook, 3, betweenTwentyAndThirty, true, 2);
        assertCatchCount(helper, angler, doubleHook, 3, aboveThirty, false, 1);

        ItemStack independentRod = new ItemStack(Items.FISHING_ROD);
        independentRod.enchant(doubleHook, 3);
        if (fish(helper, angler, independentRod, belowTen, true, false, true).size() != 1
            || fish(helper, angler, independentRod, belowTen, true, true, false).size() != 1
            || fish(helper, angler, independentRod, belowTen, true, false, false).size() != 0) {
            helper.fail(Component.literal("Double Hook bobbers did not keep separate bite windows"));
        }
        assertEarlyRemoval(helper, angler, independentRod, belowTen);

        helper.setBlock(new BlockPos(0, 0, 0), Blocks.LAVA);
        ItemStack lavaRod = new ItemStack(Items.FISHING_ROD);
        lavaRod.enchant(doubleHook, 3);
        lavaRod.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.CINDERLINE), 1);
        List<ItemStack> lavaDrops = fish(helper, angler, lavaRod, belowTen, true, true, true);
        if (lavaDrops.size() != 2 || lavaDrops.stream().anyMatch(stack -> !LAVA_LOOT.contains(stack.getItem()))) {
            helper.fail(Component.literal("Double Hook bobbers did not each roll Cinderline lava loot"));
        }
        helper.succeed();
    }

    private static void assertCatchCount(GameTestHelper helper, Player angler, Holder<Enchantment> enchantment,
                                         int level, long seed, boolean companionExpected, int expected) {
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        if (level > 0) {
            rod.enchant(enchantment, level);
        }
        int actual = fish(helper, angler, rod, seed, companionExpected, true, companionExpected).size();
        if (actual != expected) {
            helper.fail(Component.literal("Double Hook level " + level + " yielded " + actual
                + " catches; expected " + expected));
        }
    }

    private static List<ItemStack> fish(GameTestHelper helper, Player angler, ItemStack rod, long seed,
                                        boolean companionExpected, boolean primaryBites, boolean companionBites) {
        angler.setItemInHand(InteractionHand.MAIN_HAND, rod);
        int originalDamage = rod.getDamageValue();
        angler.getRandom().setSeed(seed);
        ((FishingRodItem) rod.getItem()).use(helper.getLevel(), angler, InteractionHand.MAIN_HAND);
        FishingHook hook = angler.fishing;
        if (hook == null) {
            helper.fail(Component.literal("Double Hook cast did not spawn bobber"));
        }
        FishingHook companion = ((AeDoubleHook) hook).aetherial$getCompanion();
        if ((companion != null) != companionExpected) {
            helper.fail(Component.literal("Double Hook cast spawned wrong number of bobbers"));
        }
        int ownedHooks = helper.getLevel().getEntitiesOfClass(FishingHook.class,
            new AABB(angler.blockPosition()).inflate(8.0), candidate -> candidate.getPlayerOwner() == angler).size();
        if (ownedHooks != (companionExpected ? 2 : 1)) {
            helper.fail(Component.literal("Double Hook cast spawned " + ownedHooks + " world bobbers"));
        }
        if (companion != null && (companion.isRemoved() || companion.getId() == hook.getId()
            || companion.getDeltaMovement().equals(hook.getDeltaMovement()))) {
            helper.fail(Component.literal("Double Hook did not launch distinct working bobbers"));
        }
        BlockPos fluid = helper.absolutePos(new BlockPos(0, 0, 0));
        boolean lava = helper.getLevel().getFluidState(fluid).is(net.minecraft.tags.FluidTags.LAVA);
        if (lava && companion != null && (!((AeFishingHook) hook).aetherial$hasCinderline()
            || !((AeFishingHook) companion).aetherial$hasCinderline() || !companion.fireImmune())) {
            helper.fail(Component.literal("Second Double Hook bobber lost Cinderline fire immunity"));
        }
        hook.setPos(fluid.getX() + 0.5, fluid.getY() + 0.2, fluid.getZ() + 0.5);
        if (primaryBites) {
            setNibble(helper, hook);
        }
        if (companion != null) {
            companion.setPos(fluid.getX() + 0.5, fluid.getY() + 0.2, fluid.getZ() + 0.5);
            if (companionBites) {
                setNibble(helper, companion);
            }
        }
        ((FishingRodItem) rod.getItem()).use(helper.getLevel(), angler, InteractionHand.MAIN_HAND);
        boolean hadBite = primaryBites || companionBites;
        FishingHook remaining = companion != null && hadBite ? primaryBites ? companion : hook : null;
        if (angler.fishing != remaining || remaining != null && remaining.isRemoved()) {
            helper.fail(Component.literal("Double Hook reel did not leave the unreeled bobber active"));
        }
        int firstCatches = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(fluid).inflate(2.0)).size();
        if (firstCatches != (hadBite ? 1 : 0)) {
            helper.fail(Component.literal("Double Hook first click did not catch exactly one biting bobber"));
        }
        if (remaining != null) {
            ((FishingRodItem) rod.getItem()).use(helper.getLevel(), angler, InteractionHand.MAIN_HAND);
        }
        if (angler.fishing != null || !hook.isRemoved() || companion != null && !companion.isRemoved()) {
            helper.fail(Component.literal("Double Hook reel left a bobber or player fishing pointer behind"));
        }
        List<ItemEntity> entities = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(fluid).inflate(2.0));
        List<ItemStack> catches = new ArrayList<>();
        for (ItemEntity entity : entities) {
            catches.add(entity.getItem().copy());
        }
        if (lava) {
            double surface = fluid.getY()
                + helper.getLevel().getFluidState(fluid).getHeight(helper.getLevel(), fluid);
            if (entities.stream().anyMatch(entity -> entity.getY() < surface + 0.19)) {
                helper.fail(Component.literal("Double Hook lava catch spawned inside lava"));
            }
            for (ItemEntity entity : entities) {
                for (int tick = 0; tick < 5; tick++) {
                    entity.tick();
                    if (entity.isOnFire() || entity.isRemoved() && !entity.getItem().isEmpty()) {
                        helper.fail(Component.literal("Double Hook lava catch burned during pull"));
                    }
                    if (entity.isRemoved()) {
                        break;
                    }
                }
            }
        }
        for (ItemEntity entity : entities) {
            entity.discard();
        }
        if (rod.getDamageValue() - originalDamage != catches.size()) {
            helper.fail(Component.literal("Double Hook reel durability did not match independent catches"));
        }
        return catches;
    }

    private static void assertEarlyRemoval(GameTestHelper helper, Player angler, ItemStack rod, long seed) {
        angler.setItemInHand(InteractionHand.MAIN_HAND, rod);
        angler.getRandom().setSeed(seed);
        ((FishingRodItem) rod.getItem()).use(helper.getLevel(), angler, InteractionHand.MAIN_HAND);
        FishingHook primary = angler.fishing;
        FishingHook companion = ((AeDoubleHook) primary).aetherial$getCompanion();
        if (companion == null) {
            helper.fail(Component.literal("Double Hook cleanup test did not spawn companion"));
        }
        companion.discard();
        if (angler.fishing != primary) {
            helper.fail(Component.literal("Removing companion cleared primary rod pointer"));
        }
        primary.discard();
        if (angler.fishing != null) {
            helper.fail(Component.literal("Removing primary left rod pointer behind"));
        }

        angler.getRandom().setSeed(seed);
        ((FishingRodItem) rod.getItem()).use(helper.getLevel(), angler, InteractionHand.MAIN_HAND);
        primary = angler.fishing;
        companion = ((AeDoubleHook) primary).aetherial$getCompanion();
        primary.discard();
        if (!companion.isRemoved() || angler.fishing != null) {
            helper.fail(Component.literal("Removing primary did not clean up companion"));
        }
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
