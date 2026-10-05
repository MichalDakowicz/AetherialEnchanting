package aetherial.gametest;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeEnchantments;

/** Checks the loaded definition and the live attribute used by vanilla knockback. */
public final class StableFootingTests {
    private static final double EPSILON = 0.001;

    private StableFootingTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "stable_footing_is_standard_altar_book_for_boots",
            StableFootingTests::definition);
        AeGameTest.register(event, "stable_footing_worn_levels_stack_and_cap_with_netherite",
            StableFootingTests::liveResistance);
    }

    private static void definition(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        var access = helper.getLevel().registryAccess();
        check(helper, enchantment.value().getMaxLevel() == 3,
            "Stable Footing does not have exactly three levels");
        check(helper, !AeEnchantmentProfile.isAetherial(enchantment)
                && !AeEnchantmentProfile.isRune(enchantment),
            "Stable Footing is not a Standard Book enchantment");
        for (int level = 1; level <= 3; level++) {
            check(helper, !AeBacklash.canBacklash(access, enchantment, level),
                "Stable Footing backlashes at level " + level);
        }
        check(helper, !AeBacklash.canBacklash(access, enchantment, 255),
            "Stable Footing acquired an over-cap backlash route");
        check(helper, !enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                && !enchantment.is(EnchantmentTags.ON_RANDOM_LOOT),
            "Stable Footing entered an ordinary acquisition path");
        check(helper, enchantment.value().matchingSlot(EquipmentSlot.FEET)
                && !enchantment.value().matchingSlot(EquipmentSlot.HEAD)
                && !enchantment.value().matchingSlot(EquipmentSlot.CHEST)
                && !enchantment.value().matchingSlot(EquipmentSlot.LEGS)
                && !enchantment.value().matchingSlot(EquipmentSlot.MAINHAND),
            "Stable Footing is active outside worn boots");
        check(helper, new ItemStack(Items.LEATHER_BOOTS).supportsEnchantment(enchantment)
                && new ItemStack(Items.IRON_BOOTS).supportsEnchantment(enchantment)
                && new ItemStack(Items.DIAMOND_BOOTS).supportsEnchantment(enchantment)
                && new ItemStack(Items.NETHERITE_BOOTS).supportsEnchantment(enchantment)
                && !new ItemStack(Items.DIAMOND_CHESTPLATE).supportsEnchantment(enchantment),
            "Stable Footing support is not boots only");
        check(helper, EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1))
                .is(Items.ENCHANTED_BOOK),
            "Stable Footing did not produce an enchanted book");
        helper.succeed();
    }

    private static void liveResistance(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        near(helper, resistance(player), 0.0, "unarmored baseline");
        knockbackNear(helper, player, 1.0, "unarmored baseline");

        player.setItemInHand(InteractionHand.MAIN_HAND, boots(Items.DIAMOND_BOOTS, enchantment, 3));
        player.tick();
        near(helper, resistance(player), 0.0, "held enchanted boots");
        knockbackNear(helper, player, 1.0, "held enchanted boots");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        for (int level = 1; level <= 3; level++) {
            player.setItemSlot(EquipmentSlot.FEET, boots(Items.DIAMOND_BOOTS, enchantment, level));
            player.tick();
            double expected = 0.25 * level;
            near(helper, resistance(player), expected, "worn diamond boots level " + level);
            knockbackNear(helper, player, 1.0 - expected, "worn diamond boots level " + level);
        }
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.tick();
        near(helper, resistance(player), 0.0, "removed diamond boots");

        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
        player.tick();
        near(helper, resistance(player), 0.4, "four plain netherite pieces");

        for (int level = 1; level <= 3; level++) {
            player.setItemSlot(EquipmentSlot.FEET, boots(Items.NETHERITE_BOOTS, enchantment, level));
            player.tick();
            double expected = Math.min(1.0, 0.4 + 0.25 * level);
            near(helper, resistance(player), expected, "netherite set plus level " + level);
            knockbackNear(helper, player, 1.0 - expected, "netherite set plus level " + level);
        }

        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.tick();
        near(helper, resistance(player), 0.3, "enchanted boots removed from netherite set");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        player.tick();
        near(helper, resistance(player), 0.0, "all armor removed");
        helper.succeed();
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.STABLE_FOOTING);
    }

    private static ItemStack boots(Item item, Holder<Enchantment> enchantment, int level) {
        ItemStack boots = new ItemStack(item);
        boots.enchant(enchantment, level);
        return boots;
    }

    private static double resistance(Player player) {
        return player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
    }

    private static void knockbackNear(GameTestHelper helper, Player player, double expected, String caseName) {
        player.setDeltaMovement(Vec3.ZERO);
        player.knockback(1.0, 1.0, 0.0, player.damageSources().generic(), 0.0F);
        near(helper, -player.getDeltaMovement().x, expected, "actual knockback with " + caseName);
    }

    private static void near(GameTestHelper helper, double actual, double expected, String caseName) {
        if (Math.abs(actual - expected) > EPSILON) {
            helper.fail(caseName + " gave " + actual + " rather than " + expected);
        }
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }
}
