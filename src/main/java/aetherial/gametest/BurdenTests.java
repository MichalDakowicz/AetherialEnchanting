package aetherial.gametest;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import aetherial.enchant.AeEnchantments;
import aetherial.registry.AeAttachments;

public final class BurdenTests {
    private BurdenTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "burden_ramps_caps_keeps_swaps_and_resets", BurdenTests::ramp);
    }

    private static ItemStack cursed(GameTestHelper helper, Item item) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.BURDEN), 1);
        return stack;
    }

    private static void ramp(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        double base = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        player.setItemInHand(InteractionHand.MAIN_HAND, cursed(helper, Items.DIAMOND_PICKAXE));
        for (int i = 0; i < 600; i++) tick(player);
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), base * 0.85, "Half ramp");
        player.setItemInHand(InteractionHand.MAIN_HAND, cursed(helper, Items.DIAMOND_SWORD));
        tick(player);
        check(helper, player.getData(AeAttachments.BURDEN_TICKS) == 601, "Cursed swap reset buildup");
        player.setItemInHand(InteractionHand.OFF_HAND, player.getMainHandItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        for (int i = 601; i < 1500; i++) tick(player);
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), base * 0.70, "Cap");
        player.setItemInHand(InteractionHand.MAIN_HAND, cursed(helper, Items.DIAMOND_AXE));
        tick(player);
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), base * 0.70, "Two items stacked penalties");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, cursed(helper, Items.DIAMOND_CHESTPLATE));
        tick(player);
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), base, "Reset with worn cursed armor");
        check(helper, !player.hasData(AeAttachments.BURDEN_TICKS), "Reset left buildup state");
        helper.succeed();
    }

    private static void tick(Player player) {
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
    }

    private static void near(GameTestHelper helper, double actual, double expected, String message) {
        check(helper, Math.abs(actual - expected) < 1e-8, message + ": " + actual + " != " + expected);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
