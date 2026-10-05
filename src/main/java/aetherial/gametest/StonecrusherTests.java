package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.AeConfig;
import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeEnchantments;

public final class StonecrusherTests {
    private StonecrusherTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "stonecrusher_speeds_correct_pickaxe_on_hard_blocks_only",
            StonecrusherTests::hardBlocks);
        AeGameTest.register(event, "stonecrusher_keeps_bad_tools_stone_bedrock_and_creative_normal",
            StonecrusherTests::exclusions);
        AeGameTest.register(event, "stonecrusher_is_standard_altar_only_pickaxe_book",
            StonecrusherTests::definition);
    }

    private static void hardBlocks(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        Player player = miner(helper, GameType.SURVIVAL);
        int x = 0;
        for (Block block : new Block[] {Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.ANCIENT_DEBRIS}) {
            BlockPos pos = place(helper, x++, block);
            BlockState state = helper.getLevel().getBlockState(pos);
            check(helper, state.getDestroySpeed(helper.getLevel(), pos) >= 20.0F,
                block + " is no longer in Stonecrusher's hardness range");
            ItemStack plain = new ItemStack(Items.NETHERITE_PICKAXE);
            check(helper, plain.isCorrectToolForDrops(state), block + " lost its ordinary pickaxe harvest rule");
            player.setItemSlot(EquipmentSlot.MAINHAND, plain);
            float ordinary = player.getDestroySpeed(state, pos);
            for (int level = 1; level <= 3; level++) {
                ItemStack enchanted = new ItemStack(Items.NETHERITE_PICKAXE);
                enchanted.enchant(enchantment, level);
                player.setItemSlot(EquipmentSlot.MAINHAND, enchanted);
                float actual = player.getDestroySpeed(state, pos);
                float expected = (float) (ordinary * AeConfig.stonecrusherMultiplier(level));
                check(helper, Math.abs(actual - expected) < 0.001F,
                    block + " Stonecrusher " + level + " speed was " + actual + " instead of " + expected);
            }
        }
        helper.succeed();
    }

    private static void exclusions(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        Player player = miner(helper, GameType.SURVIVAL);
        BlockPos obsidian = place(helper, 0, Blocks.OBSIDIAN);
        BlockPos stone = place(helper, 1, Blocks.STONE);
        BlockPos bedrock = place(helper, 2, Blocks.BEDROCK);

        ItemStack plain = new ItemStack(Items.NETHERITE_PICKAXE);
        player.setItemSlot(EquipmentSlot.MAINHAND, plain);
        float stoneSpeed = player.getDestroySpeed(helper.getLevel().getBlockState(stone), stone);
        float bedrockSpeed = player.getDestroySpeed(helper.getLevel().getBlockState(bedrock), bedrock);
        ItemStack enchanted = new ItemStack(Items.NETHERITE_PICKAXE);
        enchanted.enchant(enchantment, 3);
        player.setItemSlot(EquipmentSlot.MAINHAND, enchanted);
        check(helper, player.getDestroySpeed(helper.getLevel().getBlockState(stone), stone) == stoneSpeed,
            "Stonecrusher boosted ordinary stone");
        check(helper, player.getDestroySpeed(helper.getLevel().getBlockState(bedrock), bedrock) == bedrockSpeed,
            "Stonecrusher boosted unbreakable bedrock");
        check(helper, helper.getLevel().getBlockState(bedrock).getDestroySpeed(helper.getLevel(), bedrock) < 0,
            "bedrock became breakable");

        BlockState obsidianState = helper.getLevel().getBlockState(obsidian);
        ItemStack badPickaxe = new ItemStack(Items.IRON_PICKAXE);
        check(helper, !badPickaxe.isCorrectToolForDrops(obsidianState),
            "iron pickaxe unexpectedly harvests obsidian");
        player.setItemSlot(EquipmentSlot.MAINHAND, badPickaxe);
        float badToolSpeed = player.getDestroySpeed(obsidianState, obsidian);
        badPickaxe.enchant(enchantment, 3);
        check(helper, player.getDestroySpeed(obsidianState, obsidian) == badToolSpeed,
            "Stonecrusher boosted an incorrect pickaxe on obsidian");

        Player creative = miner(helper, GameType.CREATIVE);
        creative.setItemSlot(EquipmentSlot.MAINHAND, plain);
        float creativeSpeed = creative.getDestroySpeed(obsidianState, obsidian);
        creative.setItemSlot(EquipmentSlot.MAINHAND, enchanted);
        check(helper, creative.getDestroySpeed(obsidianState, obsidian) == creativeSpeed,
            "Stonecrusher changed creative mining speed");
        helper.succeed();
    }

    private static void definition(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        check(helper, enchantment.value().getMaxLevel() == 3, "Stonecrusher lost levels I–III");
        check(helper, !AeEnchantmentProfile.isAetherial(enchantment)
            && !AeEnchantmentProfile.isRune(enchantment)
            && !AeBacklash.canBacklash(helper.getLevel().registryAccess(), enchantment, 255),
            "Stonecrusher lost its Standard Book no-backlash classification");
        check(helper, !enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
            && !enchantment.is(EnchantmentTags.ON_RANDOM_LOOT),
            "Stonecrusher entered an ordinary acquisition path");
        check(helper, enchantment.value().matchingSlot(EquipmentSlot.MAINHAND)
            && !enchantment.value().matchingSlot(EquipmentSlot.OFFHAND)
            && !enchantment.value().matchingSlot(EquipmentSlot.FEET),
            "Stonecrusher slot definition is not main hand only");
        check(helper, new ItemStack(Items.IRON_PICKAXE).supportsEnchantment(enchantment)
            && new ItemStack(Items.NETHERITE_PICKAXE).supportsEnchantment(enchantment)
            && !new ItemStack(Items.IRON_SHOVEL).supportsEnchantment(enchantment),
            "Stonecrusher support is not pickaxes only");
        check(helper, EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1))
            .is(Items.ENCHANTED_BOOK), "Stonecrusher did not produce a normal enchanted book");
        helper.succeed();
    }

    private static Player miner(GameTestHelper helper, GameType mode) {
        Player player = helper.makeMockPlayer(mode);
        BlockPos position = helper.absolutePos(new BlockPos(0, 5, 0));
        player.setPos(position.getX() + 0.5, position.getY(), position.getZ() + 0.5);
        player.setOnGround(true);
        return player;
    }

    private static BlockPos place(GameTestHelper helper, int x, Block block) {
        BlockPos pos = helper.absolutePos(new BlockPos(x, 1, 0));
        helper.getLevel().setBlock(pos, block.defaultBlockState(), 3);
        return pos;
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.STONECRUSHER);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }
}
