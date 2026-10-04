package aetherial.gametest;

import aetherial.enchant.AeCurator;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.CuratorRules;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeBacklash;
import java.util.List;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** The real brushable block's cooldown and completion, separate from pure reroll arithmetic. */
public final class CuratorTests {
    private static final BlockPos SAND = new BlockPos(0, 2, 0);

    private CuratorTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "curator_is_three_level_brush_altar_book", CuratorTests::definition);
        AeGameTest.register(event, "curator_shortens_suspicious_sand_cooldown", h -> cadence(h, true));
        AeGameTest.register(event, "curator_shortens_suspicious_gravel_cooldown", h -> cadence(h, false));
        AeGameTest.register(event, "curator_brush_item_makes_early_stroke", CuratorTests::brushItemStroke);
        AeGameTest.register(event, "curator_archaeology_reroll_upgrades_one_item_from_same_table",
            CuratorTests::rareLoot);
    }

    private static void definition(GameTestHelper helper) {
        var enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.CURATOR);
        if (enchantment.value().getMaxLevel() != 3
                || AeEnchantmentProfile.isAetherial(enchantment) || AeEnchantmentProfile.isRune(enchantment)
                || AeBacklash.canBacklash(helper.getLevel().registryAccess(), enchantment, 3)
                || enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                || enchantment.is(EnchantmentTags.ON_RANDOM_LOOT)
                || !enchantment.value().isSupportedItem(new ItemStack(Items.BRUSH))
                || enchantment.value().isSupportedItem(new ItemStack(Items.IRON_SHOVEL))) {
            helper.fail("Curator definition lost three-level brush-only altar access");
        }
        helper.succeed();
    }

    private static void cadence(GameTestHelper helper, boolean sand) {
        helper.setBlock(SAND.below(), Blocks.STONE);
        helper.setBlock(SAND, sand ? Blocks.SUSPICIOUS_SAND : Blocks.SUSPICIOUS_GRAVEL);
        BrushableBlockEntity block = helper.getBlockEntity(SAND, BrushableBlockEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        for (int level = 1; level <= 3; level++) {
            int interval = CuratorRules.strokeInterval(level);
            ItemStack brush = new ItemStack(Items.BRUSH);
            brush.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(AeEnchantments.CURATOR), level);
            if (AeCurator.level(helper.getLevel(), brush) != level) helper.fail("Curator level was not read from brush");

            // Rebuild the block per level because the tenth stroke replaces it with ordinary sand/gravel.
            if (level > 1) {
                helper.setBlock(SAND, sand ? Blocks.SUSPICIOUS_SAND : Blocks.SUSPICIOUS_GRAVEL);
                block = helper.getBlockEntity(SAND, BrushableBlockEntity.class);
            }
            long first = 100L * level;
            if (block.brush(first, helper.getLevel(), player, Direction.UP, brush)) {
                helper.fail("Curator completed on its first stroke");
            }
            if (block.brush(first + interval - 1, helper.getLevel(), player, Direction.UP, brush)) {
                helper.fail("Curator accepted a stroke inside its cooldown");
            }
            if (helper.getBlockState(SAND).getValue(BlockStateProperties.DUSTED) != 1) {
                helper.fail("Cooldown did not preserve the first dusting state");
            }
            for (int stroke = 2; stroke <= 10; stroke++) {
                boolean complete = block.brush(first + (long) (stroke - 1) * interval,
                    helper.getLevel(), player, Direction.UP, brush);
                if (complete != (stroke == 10)) {
                    helper.fail("Level " + level + " stroke " + stroke + " completed=" + complete);
                }
            }
            if (!helper.getBlockState(SAND).is(sand ? Blocks.SAND : Blocks.GRAVEL)) {
                helper.fail("Curator did not finish into ordinary sand or gravel");
            }
        }
        helper.succeed();
    }

    private static void brushItemStroke(GameTestHelper helper) {
        helper.setBlock(SAND.below(), Blocks.STONE);
        helper.setBlock(SAND, Blocks.SUSPICIOUS_SAND);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(SAND);
        player.setPos(pos.getX() + 0.5, pos.getY() + 0.5 - player.getEyeHeight(), pos.getZ() + 3.5);
        player.setYRot(180.0F);
        player.setYHeadRot(180.0F);
        player.yHeadRotO = 180.0F;
        player.setXRot(0.0F);
        player.yRotO = 180.0F;
        player.xRotO = 0.0F;
        HitResult hit = ProjectileUtil.getHitResultOnViewVector(player, EntitySelector.CAN_BE_PICKED,
            player.blockInteractionRange());
        if (!(hit instanceof BlockHitResult blockHit) || !blockHit.getBlockPos().equals(pos)) {
            helper.fail("Brush ray did not hit suspicious sand at " + pos + ": " + hit.getType()
                + " at " + hit.getLocation() + ", eye " + player.getEyePosition());
        }

        ItemStack brush = new ItemStack(Items.BRUSH);
        brush.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.CURATOR), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, brush);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        // At elapsed tick 2, level III schedules its first stroke; vanilla's elapsed % 10 == 5 does not.
        Items.BRUSH.onUseTick(helper.getLevel(), player, brush, 199);
        if (helper.getBlockState(SAND).getValue(BlockStateProperties.DUSTED) != 1) {
            helper.fail("Curator's early BrushItem stroke never reached suspicious sand");
        }
        helper.succeed();
    }

    private static void rareLoot(GameTestHelper helper) {
        helper.setBlock(SAND.below(), Blocks.STONE);
        helper.setBlock(SAND, Blocks.SUSPICIOUS_SAND);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack brush = new ItemStack(Items.BRUSH);
        brush.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.CURATOR), 3);
        ItemStack snifferEgg = new ItemStack(Items.SNIFFER_EGG);
        if (!snifferEgg.is(AeCurator.RARE_ARCHAEOLOGY)) {
            helper.fail("Curator rare tag must include minecraft:sniffer_egg");
        }

        LootTable table = helper.getLevel().getServer().reloadableRegistries()
            .getLootTable(BuiltInLootTables.OCEAN_RUIN_WARM_ARCHAEOLOGY);
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(SAND)))
            .withLuck(player.getLuck())
            .withParameter(LootContextParams.THIS_ENTITY, player)
            .withParameter(LootContextParams.TOOL, brush)
            .create(LootContextParamSets.ARCHAEOLOGY);
        long commonSeed = findSeed(table, params, false);
        long rareSeed = findSeed(table, params, true);
        AeCurator.Dice before = AeCurator.holdingDice();
        AeCurator.holdDice(new AeCurator.Dice() {
            @Override public double chance(net.minecraft.world.level.Level world) { return 0.0; }
            @Override public long seed(net.minecraft.world.level.Level world) { return rareSeed; }
        });
        try {
            brushOut(helper, player, brush, commonSeed);
            List<ItemEntity> upgraded = helper.getEntities(EntityTypes.ITEM, SAND.above(), 2.0);
            if (upgraded.size() != 1 || !upgraded.getFirst().getItem().is(Items.SNIFFER_EGG)) {
                helper.fail("Curator did not upgrade a common site roll into one sniffer egg");
            }
            upgraded.getFirst().discard();

            helper.setBlock(SAND, Blocks.SUSPICIOUS_SAND);
            brushOut(helper, player, new ItemStack(Items.BRUSH), commonSeed);
            List<ItemEntity> ordinary = helper.getEntities(EntityTypes.ITEM, SAND.above(), 2.0);
            if (ordinary.size() != 1 || ordinary.getFirst().getItem().is(AeCurator.RARE_ARCHAEOLOGY)) {
                helper.fail("Plain brush did not retain the common site roll");
            }
        } finally {
            AeCurator.holdDice(before);
        }
        helper.succeed();
    }

    private static long findSeed(LootTable table, LootParams params, boolean snifferEgg) {
        for (long seed = 1; seed <= 4096; seed++) {
            var result = table.getRandomItems(params, seed);
            if (result.size() == 1 && (snifferEgg
                    ? result.getFirst().is(Items.SNIFFER_EGG)
                    : !result.getFirst().is(AeCurator.RARE_ARCHAEOLOGY))) {
                return seed;
            }
        }
        throw new IllegalStateException("Warm ocean ruins table had no matching deterministic seed");
    }

    private static void brushOut(GameTestHelper helper, Player player, ItemStack brush, long seed) {
        BrushableBlockEntity block = helper.getBlockEntity(SAND, BrushableBlockEntity.class);
        block.setLootTable(BuiltInLootTables.OCEAN_RUIN_WARM_ARCHAEOLOGY, seed);
        int interval = CuratorRules.strokeInterval(AeCurator.level(helper.getLevel(), brush));
        for (int stroke = 0; stroke < 10; stroke++) {
            boolean finished = block.brush(10000L + (long) stroke * interval,
                helper.getLevel(), player, Direction.UP, brush);
            if (finished != (stroke == 9)) helper.fail("Archaeology fixture completed at wrong stroke");
        }
    }
}
