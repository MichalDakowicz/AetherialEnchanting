package aetherial.gametest;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeEnchantmentLevels;
import aetherial.enchant.AeSifting;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Uses ServerPlayerGameMode.destroyBlock so the real player-break and drop-list events must both fire. */
public final class SiftingTests {
    private static final BlockPos SPOT = new BlockPos(0, 2, 0);

    private SiftingTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "sifting_three_level_altar_shovel", SiftingTests::definition);
        AeGameTest.register(event, "sifting_real_break_adds_one_bonus_at_each_level", SiftingTests::bonuses);
        AeGameTest.register(event, "sifting_preserves_silk_and_fortune_gravel_loot", SiftingTests::otherEnchantments);
        AeGameTest.register(event, "sifting_miss_wrong_tool_and_wrong_block_no_bonus", SiftingTests::scope);
        AeGameTest.register(event, "sifting_requires_a_player_breaker", SiftingTests::playerOnly);
    }

    private static void definition(GameTestHelper helper) {
        var enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.SIFTING);
        if (aetherial.enchant.AeEnchantmentProfile.isAetherial(enchantment)
                || aetherial.enchant.AeEnchantmentProfile.isRune(enchantment)
                || aetherial.enchant.AeBacklash.canBacklash(helper.getLevel().registryAccess(), enchantment, 3)) {
            helper.fail("Sifting lost Standard Book or no-backlash classification");
        }
        if (enchantment.value().getMaxLevel() != 3
                || enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                || enchantment.is(EnchantmentTags.ON_RANDOM_LOOT)
                || !enchantment.value().isSupportedItem(new ItemStack(Items.IRON_SHOVEL))
                || enchantment.value().isSupportedItem(new ItemStack(Items.IRON_PICKAXE))) {
            helper.fail("Sifting definition lost three-level shovel-only altar access");
        }
        helper.succeed();
    }

    private static void bonuses(GameTestHelper helper) {
        AeSifting.Dice previous = AeSifting.holdingDice();
        try {
            AeSifting.holdDice(forced(0.0, 0));
            assertMined(helper, Blocks.SAND, enchantedShovel(helper, 1), Items.SAND, Items.CLAY_BALL);
            AeSifting.holdDice(forced(0.0, 4));
            assertMined(helper, Blocks.DIRT, enchantedShovel(helper, 2), Items.DIRT, Items.COPPER_NUGGET);
            AeSifting.holdDice(forced(0.0, 6));
            assertMined(helper, Blocks.GRAVEL, enchantedShovel(helper, 3), null, Items.GOLD_NUGGET);
        } finally {
            AeSifting.holdDice(previous);
        }
        helper.succeed();
    }

    private static void otherEnchantments(GameTestHelper helper) {
        AeSifting.Dice previous = AeSifting.holdingDice();
        try {
            ItemStack silk = enchantedShovel(helper, 3);
            silk.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
            AeSifting.holdDice(forced(0.0, 5));
            assertMined(helper, Blocks.GRAVEL, silk, Items.GRAVEL, Items.IRON_NUGGET);

            ItemStack fortune = enchantedShovel(helper, 3);
            fortune.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.FORTUNE), 3);
            AeSifting.holdDice(forced(0.0, 6));
            assertMined(helper, Blocks.GRAVEL, fortune, null, Items.GOLD_NUGGET);
        } finally {
            AeSifting.holdDice(previous);
        }
        helper.succeed();
    }

    private static void scope(GameTestHelper helper) {
        AeSifting.Dice previous = AeSifting.holdingDice();
        try {
            AeSifting.holdDice(forced(1.0, 0));
            assertMined(helper, Blocks.DIRT, enchantedShovel(helper, 3), Items.DIRT, null);
            AeSifting.holdDice(forced(0.0, 0));
            ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
            pickaxe.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(AeEnchantments.SIFTING), 3);
            if (AeEnchantmentLevels.of(helper.getLevel(), pickaxe, AeEnchantments.SIFTING) != 3) {
                helper.fail("Wrong-tool fixture did not retain its injected Sifting enchantment");
            }
            assertMined(helper, Blocks.DIRT, pickaxe, Items.DIRT, null);
            assertMined(helper, Blocks.COARSE_DIRT, enchantedShovel(helper, 3), Items.COARSE_DIRT, null);
        } finally {
            AeSifting.holdDice(previous);
        }
        helper.succeed();
    }

    private static void playerOnly(GameTestHelper helper) {
        AeSifting.Dice previous = AeSifting.holdingDice();
        try {
            AeSifting.holdDice(forced(0.0, 0));
            BlockPos pos = helper.absolutePos(SPOT);
            helper.setBlock(SPOT, Blocks.DIRT);
            Block.dropResources(Blocks.DIRT.defaultBlockState(), helper.getLevel(), pos, null, null,
                enchantedShovel(helper, 3));
            List<ItemEntity> drops = drops(helper);
            if (drops.size() != 1 || !drops.getFirst().getItem().is(Items.DIRT)) {
                helper.fail("A drop without a player breaker gained a Sifting bonus");
            }
        } finally {
            AeSifting.holdDice(previous);
        }
        helper.succeed();
    }

    private static AeSifting.Dice forced(double chance, int index) {
        return new AeSifting.Dice() {
            @Override public double chance(net.minecraft.server.level.ServerLevel level) { return chance; }
            @Override public int pick(net.minecraft.server.level.ServerLevel level, int bound) { return index; }
        };
    }

    private static ItemStack enchantedShovel(GameTestHelper helper, int level) {
        ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
        shovel.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.SIFTING), level);
        return shovel;
    }

    private static void assertMined(GameTestHelper helper, Block block, ItemStack tool, Item ordinary, Item bonus) {
        helper.setBlock(SPOT, block);
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        if (!player.gameMode.destroyBlock(helper.absolutePos(SPOT)) || !helper.getBlockState(SPOT).isAir()) {
            helper.fail("Player shovel fixture did not break the block");
        }
        List<ItemEntity> drops = drops(helper);
        int expectedCount = bonus == null ? 1 : 2;
        boolean ordinaryPresent = ordinary == null
            ? drops.stream().anyMatch(e -> e.getItem().is(Items.GRAVEL) || e.getItem().is(Items.FLINT))
            : drops.stream().anyMatch(e -> e.getItem().is(ordinary));
        boolean bonusPresent = bonus == null || drops.stream().anyMatch(e -> e.getItem().is(bonus));
        if (drops.size() != expectedCount || !ordinaryPresent || !bonusPresent) {
            helper.fail("Sifting changed ordinary loot or did not add exactly one approved bonus: " + drops);
        }
        drops.forEach(ItemEntity::discard);
    }

    private static List<ItemEntity> drops(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(helper.absolutePos(SPOT)).inflate(0.5));
    }
}
