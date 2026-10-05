package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeEnchantments;

/** Exercises the real vibration listeners before their candidate queues advance. */
public final class SilentStepTests {
    private static final BlockPos SENSOR = new BlockPos(0, 2, 0);

    private SilentStepTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "silent_step_is_single_level_standard_altar_boot_book", SilentStepTests::definition);
        AeGameTest.register(event, "silent_step_halves_ordinary_and_calibrated_sculk_range",
            SilentStepTests::sensors);
        AeGameTest.register(event, "silent_step_halves_warden_vibration_range", SilentStepTests::warden);
    }

    private static void definition(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        var access = helper.getLevel().registryAccess();
        check(helper, enchantment.value().getMaxLevel() == 1, "Silent Step is not single-level");
        check(helper, !AeEnchantmentProfile.isAetherial(enchantment)
                && !AeEnchantmentProfile.isRune(enchantment)
                && !AeBacklash.canBacklash(access, enchantment, 1)
                && !AeBacklash.canBacklash(access, enchantment, 255),
            "Silent Step lost Standard Book or no-backlash classification");
        check(helper, !enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                && !enchantment.is(EnchantmentTags.ON_RANDOM_LOOT),
            "Silent Step entered an ordinary acquisition path");
        check(helper, enchantment.value().matchingSlot(EquipmentSlot.FEET)
                && !enchantment.value().matchingSlot(EquipmentSlot.HEAD)
                && !enchantment.value().matchingSlot(EquipmentSlot.CHEST)
                && !enchantment.value().matchingSlot(EquipmentSlot.LEGS)
                && !enchantment.value().matchingSlot(EquipmentSlot.MAINHAND),
            "Silent Step slot definition is not boots only");
        check(helper, new ItemStack(Items.LEATHER_BOOTS).supportsEnchantment(enchantment)
                && new ItemStack(Items.DIAMOND_BOOTS).supportsEnchantment(enchantment)
                && !new ItemStack(Items.DIAMOND_CHESTPLATE).supportsEnchantment(enchantment),
            "Silent Step item support is not boots only");
        check(helper, EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1))
                .is(Items.ENCHANTED_BOOK), "Silent Step did not create an enchanted book");
        helper.succeed();
    }

    private static void sensors(GameTestHelper helper) {
        for (var block : List.of(Blocks.SCULK_SENSOR, Blocks.CALIBRATED_SCULK_SENSOR)) {
            helper.setBlock(SENSOR.below(), Blocks.STONE);
            helper.setBlock(SENSOR, block);
            SculkSensorBlockEntity sensor = helper.getBlockEntity(SENSOR, SculkSensorBlockEntity.class);
            exercise(helper, sensor, sensor.getListener());
            helper.setBlock(SENSOR, Blocks.AIR);
        }
        helper.succeed();
    }

    private static void warden(GameTestHelper helper) {
        Warden warden = helper.spawn(EntityTypes.WARDEN, new BlockPos(0, 1, 0));
        exercise(helper, warden, new VibrationSystem.Listener(warden));
        helper.succeed();
    }

    private static void exercise(GameTestHelper helper, VibrationSystem system, VibrationSystem.Listener listener) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(0, 1, 0))));
        ItemStack enchantedBoots = new ItemStack(Items.DIAMOND_BOOTS);
        enchantedBoots.enchant(enchantment(helper), 1);
        player.setItemSlot(EquipmentSlot.FEET, enchantedBoots);

        int radius = listener.getListenerRadius();
        Vec3 center = listener.getListenerSource().getPosition(helper.getLevel()).orElseThrow();
        // Both locations are inside the ordinary radius. Crossing only its half point isolates this
        // enchantment's new rule from vanilla's event dispatch range.
        Vec3 near = center.add(radius * 0.5 - 0.5, 0.0, 0.0);
        Vec3 boundary = center.add(radius * 0.5, 0.0, 0.0);
        Vec3 far = center.add(radius * 0.5 + 0.5, 0.0, 0.0);

        for (Holder<GameEvent> event : List.of(GameEvent.STEP, GameEvent.HIT_GROUND,
                GameEvent.BLOCK_PLACE, GameEvent.BLOCK_ACTIVATE)) {
            system.getVibrationData().getSelectionStrategy().startOver();
            check(helper, listener.handleGameEvent(helper.getLevel(), event, GameEvent.Context.of(player), near),
                "near wearer vibration was not heard by " + system + ": " + event);
            check(helper, selected(helper, system), "near wearer vibration was not queued");

            system.getVibrationData().getSelectionStrategy().startOver();
            check(helper, listener.handleGameEvent(helper.getLevel(), event, GameEvent.Context.of(player), boundary),
                "half-radius boundary was excluded by " + system + ": " + event);

            system.getVibrationData().getSelectionStrategy().startOver();
            check(helper, !listener.handleGameEvent(helper.getLevel(), event, GameEvent.Context.of(player), far),
                "far wearer vibration reached " + system + ": " + event);
            check(helper, !selected(helper, system), "far wearer vibration was queued");

            player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            system.getVibrationData().getSelectionStrategy().startOver();
            check(helper, listener.handleGameEvent(helper.getLevel(), event, GameEvent.Context.of(player), far),
                "ordinary wearer vibration was hidden by " + system + ": " + event);

            player.setItemInHand(InteractionHand.MAIN_HAND, enchantedBoots);
            system.getVibrationData().getSelectionStrategy().startOver();
            check(helper, listener.handleGameEvent(helper.getLevel(), event, GameEvent.Context.of(player), far),
                "held Silent Step boots reduced hearing for " + system + ": " + event);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.FEET, enchantedBoots);
        }
    }

    private static boolean selected(GameTestHelper helper, VibrationSystem system) {
        return system.getVibrationData().getSelectionStrategy()
            .chosenCandidate(helper.getLevel().getGameTime() + 1).isPresent();
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.SILENT_STEP);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }
}
