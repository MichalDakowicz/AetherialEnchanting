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
        AeGameTest.register(event, "emberwalk_protects_fire_magma_and_campfires_only", EmberwalkTests::damage);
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
        for (var source : java.util.List.of(sources.inFire(), sources.onFire(), sources.hotFloor(), sources.campfire())) {
            float before = player.getHealth();
            player.invulnerableTime = 0;
            player.hurtServer(helper.getLevel(), source, 4);
            if (player.getHealth() != before) helper.fail("Emberwalk failed to protect " + source);
        }
        for (var source : java.util.List.of(sources.lava(), sources.generic())) {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.hurtServer(helper.getLevel(), source, 4);
            if (player.getHealth() == player.getMaxHealth()) helper.fail("Emberwalk wrongly protected " + source);
        }
        helper.succeed();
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
