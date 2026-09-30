package aetherial.gametest;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import aetherial.enchant.AeEnchantments;
import aetherial.registry.AeAttachments;

public final class BurdenTests {
    private BurdenTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "burden_ramps_caps_keeps_swaps_and_resets", BurdenTests::ramp);
        AeGameTest.register(event, "burden_lowers_actual_jump_height_and_resets", BurdenTests::jumps);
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
        for (int i = 0; i < 300; i++) tick(player);
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), base * 0.70, "Half ramp");
        player.setItemInHand(InteractionHand.MAIN_HAND, cursed(helper, Items.DIAMOND_SWORD));
        tick(player);
        check(helper, player.getData(AeAttachments.BURDEN_TICKS) == 301, "Cursed swap reset buildup");
        player.setItemInHand(InteractionHand.OFF_HAND, player.getMainHandItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        for (int i = 301; i < 900; i++) tick(player);
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), base * 0.40, "Cap");
        player.setItemInHand(InteractionHand.MAIN_HAND, cursed(helper, Items.DIAMOND_AXE));
        tick(player);
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), base * 0.40, "Two items stacked penalties");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, cursed(helper, Items.DIAMOND_CHESTPLATE));
        tick(player);
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), base, "Reset with worn cursed armor");
        check(helper, !player.hasData(AeAttachments.BURDEN_TICKS), "Reset left buildup state");
        helper.succeed();
    }

    private static void jumps(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        double normal = jumpHeight(helper, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, cursed(helper, Items.DIAMOND_PICKAXE));
        for (int i = 0; i < 300; i++) tick(player);
        jumpNear(helper, jumpHeight(helper, player), normal * 0.75, "Half ramp jump height");
        for (int i = 300; i < 600; i++) tick(player);
        jumpNear(helper, jumpHeight(helper, player), normal * 0.50, "Full ramp jump height");
        player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 100, 1));
        double burdenBoost = jumpHeight(helper, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        tick(player);
        double normalBoost = jumpHeight(helper, player);
        jumpNear(helper, burdenBoost, normalBoost * 0.50, "Jump Boost escaped Burden");
        player.removeEffect(MobEffects.JUMP_BOOST);
        jumpNear(helper, jumpHeight(helper, player), normal, "Removing Burden did not restore jumping");
        helper.succeed();
    }

    private static double jumpHeight(GameTestHelper helper, Player player) {
        player.setPos(helper.absoluteVec(new Vec3(0.5, 2, 0.5)));
        player.setOnGround(false);
        player.setDeltaMovement(Vec3.ZERO);
        double start = player.getY();
        player.jumpFromGround();
        for (int i = 0; i < 30 && player.getDeltaMovement().y > 0.0; i++) player.travel(Vec3.ZERO);
        return player.getY() - start;
    }

    private static void jumpNear(GameTestHelper helper, double actual, double expected, String message) {
        check(helper, Math.abs(actual - expected) < 1e-5, message + ": " + actual + " != " + expected);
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
