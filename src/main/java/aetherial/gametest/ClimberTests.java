package aetherial.gametest;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;

/** Checks actual displacement through vanilla's climbing movement with an enchanted chestplate. */
public final class ClimberTests {
    private static final BlockPos CLIMB = new BlockPos(0, 2, 0);
    private static final double RISE_SPEED = 0.2;
    private static final double FALL_SPEED = -0.3;
    private static final double EPSILON = 0.00001;

    private ClimberTests() {}

    public static void register(RegisterGameTestsEvent event) {
        for (Surface surface : Surface.values()) {
            AeGameTest.register(event, "climber_" + surface.name().toLowerCase(Locale.ROOT)
                + "_gaze_both_directions", h -> gaze(h, surface));
        }
        AeGameTest.register(event, "climber_gaze_threshold_and_scope", ClimberTests::scope);
    }

    private static void gaze(GameTestHelper helper, Surface surface) {
        Holder<Enchantment> climber = definition(helper);
        prepare(helper, surface);
        // A zero movement vector proves gaze supplies the climb instead of merely multiplying existing speed.
        for (int level = 1; level <= 2; level++) {
            double factor = level == 1 ? 1.5 : 2.0;
            assertNear(helper, surface + " up level " + level, RISE_SPEED * factor,
                movement(helper, climber, level, EquipmentSlot.CHEST, 0.0, 0.0, -30.0F));
            assertNear(helper, surface + " down level " + level, -0.15 * factor,
                movement(helper, climber, level, EquipmentSlot.CHEST, 0.0, 0.0, 30.0F));
        }
        helper.succeed();
    }

    private static void scope(GameTestHelper helper) {
        Holder<Enchantment> climber = definition(helper);
        prepare(helper, Surface.LADDER);
        double ordinary = movement(helper, climber, 0, EquipmentSlot.CHEST, 0.0, 0.0, -30.0F);
        assertNear(helper, "no chestplate looking up", 0.0, ordinary);
        assertNear(helper, "helmet enchantment", ordinary,
            movement(helper, climber, 2, EquipmentSlot.HEAD, 0.0, 0.0, -30.0F));

        Player player = player(helper, climber, 2, EquipmentSlot.CHEST, 0.0, 0.0, -30.0F);
        double worn = travel(player);
        assertNear(helper, "worn chestplate looking up", RISE_SPEED * 2.0, worn);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.setPos(start(helper));
        player.setDeltaMovement(Vec3.ZERO);
        assertNear(helper, "removed chestplate", ordinary, travel(player));

        assertNear(helper, "just below up threshold", 0.0,
            movement(helper, climber, 2, EquipmentSlot.CHEST, 0.0, 0.0, -29.9F));
        assertNear(helper, "just below down threshold", 0.0,
            movement(helper, climber, 2, EquipmentSlot.CHEST, 0.0, 0.0, 29.9F));
        assertNear(helper, "horizon preserves vanilla ascent", RISE_SPEED,
            movement(helper, climber, 2, EquipmentSlot.CHEST, RISE_SPEED, 0.0, 0.0F));
        assertNear(helper, "horizon preserves vanilla descent", -0.15,
            movement(helper, climber, 2, EquipmentSlot.CHEST, FALL_SPEED, 0.0, 0.0F));
        assertNear(helper, "downward gaze overrides upward velocity", -0.3,
            movement(helper, climber, 2, EquipmentSlot.CHEST, RISE_SPEED, 0.0, 30.0F));
        assertNear(helper, "upward gaze overrides falling velocity", 0.4,
            movement(helper, climber, 2, EquipmentSlot.CHEST, FALL_SPEED, 0.0, -30.0F));

        helper.setBlock(CLIMB, Blocks.AIR);
        double openAir = movement(helper, climber, 2, EquipmentSlot.CHEST, FALL_SPEED, 0.0, -30.0F);
        double plainAir = movement(helper, climber, 0, EquipmentSlot.CHEST, FALL_SPEED, 0.0, -30.0F);
        assertNear(helper, "air fall", plainAir, openAir);

        helper.setBlock(CLIMB, Blocks.COBWEB);
        double otherVine = movement(helper, climber, 2, EquipmentSlot.CHEST, FALL_SPEED, 0.0, -30.0F);
        double plainOtherVine = movement(helper, climber, 0, EquipmentSlot.CHEST, FALL_SPEED, 0.0, -30.0F);
        assertNear(helper, "cobweb", plainOtherVine, otherVine);

        prepare(helper, Surface.LADDER);
        Player crouchedLadder = player(helper, climber, 2, EquipmentSlot.CHEST, FALL_SPEED, 0.0, 30.0F);
        crouchedLadder.setShiftKeyDown(true);
        assertNear(helper, "crouching holds ladder", 0.0, travel(crouchedLadder));
        Player crouchedAscent = player(helper, climber, 2, EquipmentSlot.CHEST, 0.0, 0.0, -30.0F);
        crouchedAscent.setShiftKeyDown(true);
        assertNear(helper, "crouching still allows ascent", 0.4, travel(crouchedAscent));

        prepare(helper, Surface.SCAFFOLDING);
        Player plainCrouchedScaffold = player(helper, climber, 0, EquipmentSlot.CHEST, FALL_SPEED, 0.0, 30.0F);
        plainCrouchedScaffold.setShiftKeyDown(true);
        double plainScaffoldDescent = travel(plainCrouchedScaffold);
        Player crouchedScaffold = player(helper, climber, 2, EquipmentSlot.CHEST, FALL_SPEED, 0.0, 30.0F);
        crouchedScaffold.setShiftKeyDown(true);
        double scaffoldDescent = travel(crouchedScaffold);
        assertNear(helper, "crouching descends scaffolding", -0.3, scaffoldDescent);
        assertNear(helper, "vanilla scaffold descent", -0.15, plainScaffoldDescent);

        Player plainHorizontal = player(helper, climber, 0, EquipmentSlot.CHEST, 0.0, 0.03, -30.0F);
        Player enchantedHorizontal = player(helper, climber, 2, EquipmentSlot.CHEST, 0.0, 0.03, -30.0F);
        double plainX = plainHorizontal.getX();
        double enchantedX = enchantedHorizontal.getX();
        travel(plainHorizontal);
        travel(enchantedHorizontal);
        assertNear(helper, "horizontal movement", plainHorizontal.getX() - plainX,
            enchantedHorizontal.getX() - enchantedX);
        helper.succeed();
    }

    private static Holder<Enchantment> definition(GameTestHelper helper) {
        Holder<Enchantment> climber = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.CLIMBER);
        if (climber.value().getMaxLevel() != 2
            || !climber.value().matchingSlot(EquipmentSlot.CHEST)
            || climber.value().matchingSlot(EquipmentSlot.HEAD)
            || !new ItemStack(Items.DIAMOND_CHESTPLATE).supportsEnchantment(climber)
            || new ItemStack(Items.DIAMOND_HELMET).supportsEnchantment(climber)) {
            helper.fail(Component.literal("Climber definition is not chestplate-only with two levels"));
        }
        return climber;
    }

    private static void prepare(GameTestHelper helper, Surface surface) {
        BlockState state = switch (surface) {
            case LADDER -> Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
            case VINE -> Blocks.VINE.defaultBlockState().setValue(VineBlock.NORTH, true);
            case SCAFFOLDING -> Blocks.SCAFFOLDING.defaultBlockState();
            case WEEPING_VINES -> Blocks.WEEPING_VINES.defaultBlockState();
            case WEEPING_VINES_PLANT -> Blocks.WEEPING_VINES_PLANT.defaultBlockState();
            case TWISTING_VINES -> Blocks.TWISTING_VINES.defaultBlockState();
            case TWISTING_VINES_PLANT -> Blocks.TWISTING_VINES_PLANT.defaultBlockState();
            case CAVE_VINES -> Blocks.CAVE_VINES.defaultBlockState();
            case CAVE_VINES_PLANT -> Blocks.CAVE_VINES_PLANT.defaultBlockState();
        };
        helper.setBlock(CLIMB.offset(0, 0, 1), Blocks.STONE);
        helper.setBlock(CLIMB.below(), Blocks.STONE);
        helper.setBlock(CLIMB.above(), Blocks.STONE);
        helper.setBlock(CLIMB, state);
    }

    private static double movement(GameTestHelper helper, Holder<Enchantment> climber, int level,
                                   EquipmentSlot slot, double vertical, double horizontal, float pitch) {
        return travel(player(helper, climber, level, slot, vertical, horizontal, pitch));
    }

    private static Player player(GameTestHelper helper, Holder<Enchantment> climber, int level,
                                 EquipmentSlot slot, double vertical, double horizontal, float pitch) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(start(helper));
        player.setDeltaMovement(horizontal, vertical, 0.0);
        player.setXRot(pitch);
        if (level > 0) {
            ItemStack armour = new ItemStack(slot == EquipmentSlot.CHEST ? Items.DIAMOND_CHESTPLATE
                : Items.DIAMOND_HELMET);
            armour.enchant(climber, level);
            player.setItemSlot(slot, armour);
        }
        return player;
    }

    private static Vec3 start(GameTestHelper helper) {
        BlockPos absolute = helper.absolutePos(CLIMB);
        return new Vec3(absolute.getX() + 0.5, absolute.getY() + 0.5, absolute.getZ() + 0.5);
    }

    private static double travel(Player player) {
        double before = player.getY();
        player.travel(Vec3.ZERO);
        return player.getY() - before;
    }

    private static void assertNear(GameTestHelper helper, String caseName, double expected, double actual) {
        if (Math.abs(expected - actual) > EPSILON) {
            helper.fail(Component.literal(caseName + ": expected " + expected + " vertical blocks, got " + actual));
        }
    }

    private enum Surface {
        LADDER, VINE, SCAFFOLDING, WEEPING_VINES, WEEPING_VINES_PLANT,
        TWISTING_VINES, TWISTING_VINES_PLANT, CAVE_VINES, CAVE_VINES_PLANT
    }
}
