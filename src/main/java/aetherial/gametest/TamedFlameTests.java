package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.registry.AeBlocks;

public final class TamedFlameTests {
    private static final BlockPos FIRE = new BlockPos(2, 1, 2);

    private TamedFlameTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "tamed_flame_ignition_and_neighbor_updates_preserve_identity", TamedFlameTests::ignition);
        AeGameTest.register(event, "tamed_flame_burns_fuel_without_spreading_but_ordinary_fire_spreads", TamedFlameTests::neighbors);
        AeGameTest.register(event, "tamed_flame_keeps_normal_damage_and_extinguishing", TamedFlameTests::normalRules);
    }

    private static void ignition(GameTestHelper helper) {
        helper.setBlock(FIRE.below(), Blocks.NETHERRACK);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack lighter = new ItemStack(Items.FLINT_AND_STEEL);
        var enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.TAMED_FLAME);
        lighter.enchant(enchantment, 1);
        player.setItemSlot(EquipmentSlot.MAINHAND, lighter);
        BlockPos clicked = helper.absolutePos(FIRE.below());
        lighter.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, lighter,
            new BlockHitResult(Vec3.atCenterOf(clicked), Direction.UP, clicked, false)));
        if (!helper.getBlockState(FIRE).is(AeBlocks.TAMED_FIRE.get())) helper.fail("Enchanted lighter placed ordinary fire");
        helper.setBlock(FIRE.east(), Blocks.WOOL.white());
        if (!helper.getBlockState(FIRE).is(AeBlocks.TAMED_FIRE.get())) helper.fail("Neighbor update untamed fire");
        if (enchantment.value().getMaxLevel() != 1 || enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                || enchantment.is(EnchantmentTags.ON_RANDOM_LOOT)
                || !enchantment.value().isSupportedItem(lighter)
                || enchantment.value().isSupportedItem(new ItemStack(Items.FIRE_CHARGE))) {
            helper.fail("Tamed Flame lost flint-and-steel altar-only definition");
        }
        helper.succeed();
    }

    private static void neighbors(GameTestHelper helper) {
        withFireTicks(helper, () -> neighborsWithFireTicks(helper));
    }

    private static void neighborsWithFireTicks(GameTestHelper helper) {
        BlockPos absolute = helper.absolutePos(FIRE);
        var level = helper.getLevel();
        helper.setBlock(FIRE.below(), Blocks.NETHERRACK);
        helper.setBlock(FIRE.east().below(), Blocks.NETHERRACK);
        helper.setBlock(FIRE.east(), Blocks.WOOL.white());
        helper.setBlock(FIRE, AeBlocks.TAMED_FIRE.get());
        RandomSource random = RandomSource.create(9237);
        boolean burnedFuel = false;
        // Fresh low-age flames exercise the burnout branch that may replace consumed fuel with fire.
        // One ageing flame and one wool block gave that branch only one chance and missed a mutation.
        for (int i = 0; i < 64; i++) {
            helper.setBlock(FIRE, AeBlocks.TAMED_FIRE.get());
            helper.setBlock(FIRE.east(), Blocks.WOOL.white());
            level.getBlockState(absolute).tick(level, absolute, random);
            burnedFuel |= helper.getBlockState(FIRE.east()).isAir();
            for (BlockPos candidate : BlockPos.betweenClosed(FIRE.offset(-1, -1, -1), FIRE.offset(1, 4, 1))) {
                if (!candidate.equals(FIRE) && (helper.getBlockState(candidate).is(Blocks.FIRE)
                        || helper.getBlockState(candidate).is(AeBlocks.TAMED_FIRE.get()))) {
                    helper.fail("Tamed fire created a second fire block at " + candidate);
                }
            }
        }
        if (!burnedFuel) helper.fail("Tamed fire never consumed neighboring wool");
        helper.setBlock(FIRE, Blocks.FIRE);
        helper.setBlock(FIRE.east(), Blocks.WOOL.white());
        for (int i = 0; i < 400 && helper.getBlockState(FIRE.east()).is(Blocks.WOOL.white()); i++) {
            level.getBlockState(absolute).tick(level, absolute, random);
        }
        if (helper.getBlockState(FIRE.east()).is(Blocks.WOOL.white())) helper.fail("Control fire never burned: spread fixture inactive");
        helper.succeed();
    }

    private static void normalRules(GameTestHelper helper) {
        withFireTicks(helper, () -> normalRulesWithFireTicks(helper));
    }

    private static void normalRulesWithFireTicks(GameTestHelper helper) {
        helper.setBlock(FIRE.below(), Blocks.STONE);
        helper.setBlock(FIRE, AeBlocks.TAMED_FIRE.get().defaultBlockState().setValue(FireBlock.AGE, 5));
        BlockPos absolute = helper.absolutePos(FIRE);
        helper.getLevel().getBlockState(absolute).tick(helper.getLevel(), absolute, RandomSource.create(42));
        if (!helper.getBlockState(FIRE).isAir()) helper.fail("Unsupported aged tame fire did not extinguish");
        helper.setBlock(FIRE.below(), Blocks.NETHERRACK);
        helper.setBlock(FIRE, AeBlocks.TAMED_FIRE.get());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.hurtServer(helper.getLevel(), player.damageSources().inFire(), 2);
        if (player.getHealth() == player.getMaxHealth()) helper.fail("Tamed Flame made wearer fire immune");
        helper.setBlock(FIRE, Blocks.WATER);
        if (!helper.getBlockState(FIRE).is(Blocks.WATER)) helper.fail("Water failed to extinguish tame fire");
        helper.succeed();
    }

    private static void withFireTicks(GameTestHelper helper, Runnable body) {
        var rules = helper.getLevel().getGameRules();
        int previous = rules.get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
        // Headless test regions sit far from tracked players. Vanilla skips the entire fire lifecycle
        // outside that radius, so the fixture must enable it and restore the shared world rule afterward.
        rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, -1, helper.getLevel().getServer());
        try {
            body.run();
        } finally {
            rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, previous, helper.getLevel().getServer());
        }
    }
}
