package aetherial.gametest;

import java.util.function.DoubleSupplier;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeBacklashDice;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.VisionSight;
import aetherial.registry.AeDataComponents;

/** The registered helmet definition and its incoming-damage consequence, checked in the running game. */
public final class VisionTests {
    private VisionTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "vision_is_helmet_only_and_dangerous_at_level_one", VisionTests::definition);
        AeGameTest.register(event, "vision_backlash_sets_a_thirty_tick_blackout", VisionTests::blackout);
    }

    private static void definition(GameTestHelper helper) {
        Holder<Enchantment> vision = holder(helper);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);

        if (vision.value().getMaxLevel() != 2) {
            helper.fail(Component.literal("Vision's declared maximum is not II"));
        }
        if (!vision.value().matchingSlot(EquipmentSlot.HEAD)
            || vision.value().matchingSlot(EquipmentSlot.CHEST)) {
            helper.fail(Component.literal("Vision's worn slot is not helmet-only"));
        }
        if (!helmet.supportsEnchantment(vision) || chestplate.supportsEnchantment(vision)) {
            helper.fail(Component.literal("Vision's supported-item definition is not helmet-only"));
        }
        if (!AeBacklash.canBacklash(helper.getLevel().registryAccess(), vision, 1)) {
            helper.fail(Component.literal("Vision is not dangerous from level I"));
        }
        helper.succeed();
    }

    private static void blackout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack helmet = new ItemStack(Items.NETHERITE_HELMET);
        helmet.enchant(holder(helper), 1);
        player.setItemSlot(EquipmentSlot.HEAD, helmet);

        long hitTime = level.getGameTime();
        DoubleSupplier previous = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try {
            player.hurtServer(level, level.damageSources().magic(), 1.0F);

            Long expiry = helmet.get(AeDataComponents.VISION_BLACKOUT_UNTIL.get());
            long expectedExpiry = VisionSight.blackoutExpiry(hitTime);
            if (expiry == null || expiry != expectedExpiry || expiry - hitTime != 30L) {
                helper.fail(Component.literal("Vision did not store its expected blackout expiry on the helmet"));
            }
            if (!VisionSight.blackoutActive(expiry, hitTime) || VisionSight.blackoutActive(expiry, expectedExpiry)) {
                helper.fail(Component.literal("Vision's blackout does not last exactly thirty ticks"));
            }
            if (player.hasEffect(MobEffects.NIGHT_VISION)) {
                helper.fail(Component.literal("Vision used a night-vision potion effect"));
            }
        } finally {
            AeBacklashDice.hold(previous);
        }
        helper.succeed();
    }

    private static Holder<Enchantment> holder(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.VISION);
    }
}
