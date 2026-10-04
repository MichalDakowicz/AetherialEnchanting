package aetherial.gametest;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeLightfoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.WeightedPressurePlateBlock;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import java.util.List;

public final class LightfootTests {
    private static final BlockPos TRIGGER = new BlockPos(2, 2, 2);

    private LightfootTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "lightfoot_is_single_level_boots_and_altar_only", LightfootTests::equipment);
        AeGameTest.register(event, "lightfoot_skips_normal_pressure_plate", h -> plate(h, Blocks.STONE_PRESSURE_PLATE));
        AeGameTest.register(event, "lightfoot_skips_weighted_pressure_plate", h -> plate(h, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE));
        AeGameTest.register(event, "lightfoot_skips_tripwire", LightfootTests::tripwire);
        AeGameTest.register(event, "lightfoot_silences_near_and_far_steps_and_landings", LightfootTests::vibrations);
        AeGameTest.register(event, "lightfoot_silences_calibrated_sculk", LightfootTests::calibratedSensor);
        AeGameTest.register(event, "lightfoot_keeps_other_vibrations_audible", LightfootTests::otherVibrations);
        AeGameTest.register(event, "lightfoot_skips_sensor_direct_step", LightfootTests::directSensorStep);
    }

    private static void equipment(GameTestHelper helper) {
        var enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.LIGHTFOOT);
        if (enchantment.value().getMaxLevel() != 1
                || enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                || enchantment.is(EnchantmentTags.ON_RANDOM_LOOT)
                || !enchantment.value().isSupportedItem(new ItemStack(Items.IRON_BOOTS))
                || enchantment.value().isSupportedItem(new ItemStack(Items.IRON_CHESTPLATE))) {
            helper.fail("Lightfoot definition lost single-level boot-only altar access");
        }
        Player player = wearer(helper);
        if (!AeLightfoot.isWearing(player)) helper.fail("Worn Lightfoot boots were not found");
        player.setItemSlot(EquipmentSlot.MAINHAND, player.getItemBySlot(EquipmentSlot.FEET));
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        if (AeLightfoot.isWearing(player)) helper.fail("Held Lightfoot boots counted as worn");
        helper.succeed();
    }

    private static void plate(GameTestHelper helper, Block plate) {
        helper.setBlock(TRIGGER.below(), Blocks.STONE);
        helper.setBlock(TRIGGER, plate);
        Player player = placedWearer(helper, TRIGGER);
        walkInside(player);
        if (plateSignal(helper, plate) != 0) helper.fail("Lightfoot activated " + plate);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        walkInside(player);
        if (plateSignal(helper, plate) == 0) helper.fail("Ordinary player did not activate " + plate);
        helper.succeed();
    }

    private static int plateSignal(GameTestHelper helper, Block plate) {
        var state = helper.getBlockState(TRIGGER);
        if (plate instanceof WeightedPressurePlateBlock) return state.getValue(WeightedPressurePlateBlock.POWER);
        if (plate instanceof PressurePlateBlock) return state.getValue(PressurePlateBlock.POWERED) ? 15 : 0;
        throw new IllegalArgumentException("Not a pressure plate: " + plate);
    }

    private static void tripwire(GameTestHelper helper) {
        helper.setBlock(TRIGGER.below(), Blocks.STONE);
        helper.setBlock(TRIGGER, Blocks.TRIPWIRE);
        Player player = placedWearer(helper, TRIGGER);
        walkInside(player);
        if (helper.getBlockState(TRIGGER).getValue(TripWireBlock.POWERED)) {
            helper.fail("Lightfoot activated tripwire");
        }
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        walkInside(player);
        if (!helper.getBlockState(TRIGGER).getValue(TripWireBlock.POWERED)) {
            helper.fail("Ordinary player did not activate tripwire");
        }
        helper.succeed();
    }

    private static void vibrations(GameTestHelper helper) {
        SculkSensorBlockEntity sensor = sensor(helper);
        Player player = wearer(helper);
        BlockPos center = helper.absolutePos(TRIGGER);
        for (int distance : new int[]{1, 5}) {
            Vec3 source = Vec3.atCenterOf(center.offset(-distance, 1, 0));
            for (Holder<GameEvent> event : List.of(GameEvent.STEP, GameEvent.HIT_GROUND)) {
                sensor.getVibrationData().getSelectionStrategy().startOver();
                helper.getLevel().gameEvent(event, source, GameEvent.Context.of(player));
                if (accepted(helper, sensor)) helper.fail("Lightfoot movement reached sculk at distance " + distance);
                player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
                helper.getLevel().gameEvent(event, source, GameEvent.Context.of(player));
                if (!accepted(helper, sensor)) helper.fail("Ordinary movement was not heard at distance " + distance);
                equip(helper, player);
            }
        }
        helper.succeed();
    }

    private static void otherVibrations(GameTestHelper helper) {
        SculkSensorBlockEntity sensor = sensor(helper);
        Player player = wearer(helper);
        Vec3 source = Vec3.atCenterOf(helper.absolutePos(TRIGGER).offset(1, 1, 0));
        helper.getLevel().gameEvent(GameEvent.BLOCK_PLACE, source, GameEvent.Context.of(player));
        if (!accepted(helper, sensor)) helper.fail("Lightfoot hid a non-movement vibration");
        helper.succeed();
    }

    private static void calibratedSensor(GameTestHelper helper) {
        SculkSensorBlockEntity sensor = sensor(helper, Blocks.CALIBRATED_SCULK_SENSOR);
        Player player = wearer(helper);
        Vec3 source = Vec3.atCenterOf(helper.absolutePos(TRIGGER).offset(1, 1, 0));
        helper.getLevel().gameEvent(GameEvent.STEP, source, GameEvent.Context.of(player));
        if (accepted(helper, sensor)) helper.fail("Lightfoot step reached calibrated sculk");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        helper.getLevel().gameEvent(GameEvent.STEP, source, GameEvent.Context.of(player));
        if (!accepted(helper, sensor)) helper.fail("Ordinary step did not reach calibrated sculk");
        helper.succeed();
    }

    private static void directSensorStep(GameTestHelper helper) {
        SculkSensorBlockEntity sensor = sensor(helper);
        Player player = wearer(helper);
        BlockPos pos = helper.absolutePos(TRIGGER);
        SculkSensorBlock block = (SculkSensorBlock) helper.getBlockState(TRIGGER).getBlock();
        block.stepOn(helper.getLevel(), pos, helper.getBlockState(TRIGGER), player);
        if (accepted(helper, sensor)) helper.fail("Lightfoot forced a direct sculk step vibration");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        block.stepOn(helper.getLevel(), pos, helper.getBlockState(TRIGGER), player);
        if (!accepted(helper, sensor)) helper.fail("Ordinary direct sculk step was not heard");
        helper.succeed();
    }

    private static SculkSensorBlockEntity sensor(GameTestHelper helper) {
        return sensor(helper, Blocks.SCULK_SENSOR);
    }

    private static SculkSensorBlockEntity sensor(GameTestHelper helper, Block block) {
        helper.setBlock(TRIGGER.below(), Blocks.STONE);
        helper.setBlock(TRIGGER, block);
        return helper.getBlockEntity(TRIGGER, SculkSensorBlockEntity.class);
    }

    private static boolean accepted(GameTestHelper helper, SculkSensorBlockEntity sensor) {
        return sensor.getVibrationData().getSelectionStrategy()
            .chosenCandidate(helper.getLevel().getGameTime() + 1).isPresent();
    }

    private static Player placedWearer(GameTestHelper helper, BlockPos relativePos) {
        Player player = wearer(helper);
        BlockPos pos = helper.absolutePos(relativePos);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (!helper.getLevel().addFreshEntity(player)) helper.fail("Could not add mock player to trigger test");
        return player;
    }

    private static void walkInside(Player player) {
        // This is Entity's real block-effect traversal. Pressure plates run an entity query, so the
        // mock player must also be present in the level; calling the Lightfoot helper alone proves less.
        player.applyEffectsFromBlocks(player.position(), player.position());
    }

    private static Player wearer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        equip(helper, player);
        return player;
    }

    private static void equip(GameTestHelper helper, Player player) {
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.LIGHTFOOT), 1);
        player.setItemSlot(EquipmentSlot.FEET, boots);
    }
}
