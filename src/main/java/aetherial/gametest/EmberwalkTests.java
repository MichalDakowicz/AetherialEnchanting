package aetherial.gametest;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;

public final class EmberwalkTests {
    private EmberwalkTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "emberwalk_protects_magma_and_campfires_but_not_burning", EmberwalkTests::damage);
        AeGameTest.register(event, "emberwalk_ground_fire_contact_preserves_other_burns", EmberwalkTests::contact);
        AeGameTest.register(event, "emberwalk_requires_worn_boots_and_stays_altar_only", EmberwalkTests::equipment);
    }

    private static void damage(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.EMBERWALK);
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.enchant(enchantment, 1);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        var sources = player.damageSources();
        for (var source : java.util.List.of(sources.hotFloor(), sources.campfire())) {
            float before = player.getHealth();
            player.invulnerableTime = 0;
            player.hurtServer(helper.getLevel(), source, 4);
            if (player.getHealth() != before) helper.fail("Emberwalk failed to protect " + source);
        }
        for (var source : java.util.List.of(sources.inFire(), sources.onFire(), sources.lava(), sources.generic())) {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.hurtServer(helper.getLevel(), source, 4);
            if (player.getHealth() == player.getMaxHealth()) helper.fail("Emberwalk wrongly protected " + source);
        }
        helper.succeed();
    }

    private static void contact(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var feet = new net.minecraft.core.BlockPos(2, 1, 2);
        var absolute = helper.absolutePos(feet);
        helper.setBlock(feet.below(), net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(feet, net.minecraft.world.level.block.Blocks.FIRE);
        player.setPos(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 0.5);
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.EMBERWALK), 1);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.setRemainingFireTicks(-1);
        float health = player.getHealth();
        applyFire(helper, player, absolute);
        if (player.getRemainingFireTicks() != -1 || player.getHealth() != health)
            helper.fail("Supported fire at feet ignited or damaged Emberwalk wearer");
        player.setRemainingFireTicks(100);
        applyFire(helper, player, absolute);
        if (player.getRemainingFireTicks() != 100) helper.fail("Floor fire extinguished an existing burn");
        player.setRemainingFireTicks(-1);
        player.invulnerableTime = 0;
        // A wall flame without a floor remains dangerous even when it touches the feet.
        helper.setBlock(feet.below(), net.minecraft.world.level.block.Blocks.AIR);
        applyFire(helper, player, absolute);
        if (player.getRemainingFireTicks() < 0 || player.getHealth() == health)
            helper.fail("Unsupported wall flame was protected");
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        player.setRemainingFireTicks(-1);
        helper.setBlock(feet, net.minecraft.world.level.block.Blocks.STONE);
        applyFire(helper, player, absolute.above());
        if (player.getRemainingFireTicks() < 0 || player.getHealth() == player.getMaxHealth())
            helper.fail("Fire above feet was protected");
        helper.succeed();
    }

    private static void applyFire(GameTestHelper helper, net.minecraft.world.entity.Entity entity,
            net.minecraft.core.BlockPos pos) {
        var effects = new net.minecraft.world.entity.InsideBlockEffectApplier.StepBasedCollector();
        net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState()
            .entityInside(helper.getLevel(), pos, entity, effects, true);
        effects.applyAndClear(entity);
    }

    private static void equipment(GameTestHelper helper) {
        var enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.EMBERWALK);
        if (enchantment.value().getMaxLevel() != 1 || enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                || enchantment.is(EnchantmentTags.ON_RANDOM_LOOT)
                || !enchantment.value().isSupportedItem(new ItemStack(Items.IRON_BOOTS))
                || enchantment.value().isSupportedItem(new ItemStack(Items.IRON_CHESTPLATE))) {
            helper.fail("Emberwalk definition lost its single-level boot-only altar route");
        }
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.enchant(enchantment, 1);
        player.setItemSlot(EquipmentSlot.MAINHAND, boots);
        player.hurtServer(helper.getLevel(), player.damageSources().inFire(), 4);
        if (player.getHealth() == player.getMaxHealth()) helper.fail("Held boots protected against fire");
        helper.succeed();
    }
}
