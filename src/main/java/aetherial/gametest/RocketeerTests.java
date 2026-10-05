package aetherial.gametest;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeAirborn;
import aetherial.enchant.AePhantomMantle;
import aetherial.enchant.AeRocketeer;
import aetherial.registry.AeAttachments;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class RocketeerTests {
    private RocketeerTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "rocketeer_uses_inventory_rockets_on_elytra_and_mantle", RocketeerTests::boost);
        AeGameTest.register(event, "rocketeer_uses_offhand_rocket_on_fresh_press_only", RocketeerTests::press);
        AeGameTest.register(event, "rocketeer_first_jump_stays_normal_without_spending_rocket", RocketeerTests::ordinaryJump);
        AeGameTest.register(event, "rocketeer_two_presses_rearm_after_landing", RocketeerTests::landing);
        AeGameTest.register(event, "rocketeer_airborne_second_press_fires_without_another_jump", RocketeerTests::airbornePress);
        AeGameTest.register(event, "rocketeer_ground_taps_expire_without_spending_rocket", RocketeerTests::expiredPress);
        AeGameTest.register(event, "rocketeer_airborn_takeoff_rises_two_blocks_then_fires_full_rocket", RocketeerTests::takeoff);
        AeGameTest.register(event, "rocketeer_refuses_missing_ammo_airborn_and_spent_wings", RocketeerTests::refusals);
        AeGameTest.register(event, "rocketeer_takeoff_respects_ceiling_collision", RocketeerTests::ceiling);
        AeGameTest.register(event, "rocketeer_cancels_takeoff_when_wings_are_removed", RocketeerTests::removed);
        AeGameTest.register(event, "rocketeer_slow_falling_does_not_shorten_takeoff", RocketeerTests::slowFalling);
        AeGameTest.register(event, "rocketeer_hover_rocket_lifts_two_blocks_and_resumes_hover", RocketeerTests::hoverLift);
        AeGameTest.register(event, "rocketeer_hover_lift_respects_ceiling_collision", RocketeerTests::hoverCeiling);
    }

    private static Player wearer(GameTestHelper helper, boolean mantle, boolean airborn) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(2, 8, 2));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        player.setXRot(0);
        player.setYRot(0);
        ItemStack chest = new ItemStack(mantle ? Items.DIAMOND_CHESTPLATE : Items.ELYTRA);
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        chest.enchant(registry.getOrThrow(AeEnchantments.ROCKETEER), 1);
        if (airborn) chest.enchant(registry.getOrThrow(AeEnchantments.AIRBORN), 1);
        if (mantle) {
            chest.enchant(registry.getOrThrow(AeEnchantments.PHANTOM_MANTLE), 1);
            AePhantomMantle.bind(chest, 0);
        }
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        return player;
    }

    private static ItemStack ammo(Player player, int slot) {
        ItemStack source = new ItemStack(Items.FIREWORK_ROCKET, 4);
        source.set(DataComponents.FIREWORKS, new Fireworks(2, List.of()));
        player.getInventory().setItem(slot, source);
        return source;
    }

    private static List<FireworkRocketEntity> rockets(GameTestHelper helper, Player player) {
        // These rockets attach at the wearer's position. The old 16-block scan crossed into the
        // neighboring empty-structure fixtures, whose centers can be only 14 blocks apart.
        return helper.getLevel().getEntitiesOfClass(FireworkRocketEntity.class,
            player.getBoundingBox().inflate(3), rocket -> rocket.getOwner() == player);
    }

    private static void boost(GameTestHelper helper) {
        for (boolean mantle : new boolean[]{false, true}) {
            Player player = wearer(helper, mantle, false);
            ItemStack source = ammo(player, 20);
            player.setOnGround(false);
            player.startFallFlying();
            check(helper, AeRocketeer.onInput(player, false, true) && source.getCount() == 3,
                "Gliding inventory boost did not spend one rocket");
            var spawned = rockets(helper, player);
            check(helper, spawned.size() == 1 && spawned.getFirst().getItem().get(DataComponents.FIREWORKS)
                .equals(source.get(DataComponents.FIREWORKS)), "Rocket lost its components or was not attached");
            spawned.getFirst().tick();
            check(helper, Math.abs(player.getDeltaMovement().z - 0.85) < 0.00001,
                "Rocketeer did not use vanilla rocket thrust");
        }
        helper.succeed();
    }

    private static void press(GameTestHelper helper) {
        Player player = wearer(helper, false, false);
        ItemStack source = ammo(player, 40);
        player.setOnGround(false);
        player.startFallFlying();
        check(helper, AeRocketeer.onInput(player, false, true), "Offhand rocket was not found");
        check(helper, !AeRocketeer.onInput(player, true, true) && !AeRocketeer.onInput(player, true, false)
            && source.getCount() == 3 && rockets(helper, player).size() == 1,
            "A held or released jump consumed another rocket");
        check(helper, AeRocketeer.onInput(player, false, true) && source.getCount() == 2,
            "A second fresh press did not use a second rocket");
        helper.succeed();
    }

    private static void takeoff(GameTestHelper helper) {
        for (boolean mantle : new boolean[]{false, true}) {
            Player player = wearer(helper, mantle, true);
            ItemStack source = ammo(player, 20);
            player.setOnGround(true);
            check(helper, twoPresses(helper, player) && source.getCount() == 3
                && !player.isFallFlying() && rockets(helper, player).isEmpty(),
                "Second Space press did not reserve exactly one rocket before gliding");
            double initial = player.getData(AeAttachments.ROCKETEER_TAKEOFF).originY();
            check(helper, !AeRocketeer.onInput(player, true, true)
                && !AeRocketeer.onInput(player, true, false)
                && !AeRocketeer.onInput(player, false, true) && source.getCount() == 3
                && !player.tryToStartFallFlying(), "An unfinished takeoff spent another rocket or started gliding early");
            double peak = player.getY();
            for (int i = 0; i < 20 && !player.isFallFlying(); i++) {
                player.travel(Vec3.ZERO);
                peak = Math.max(peak, player.getY());
            }
            check(helper, Math.abs(peak - initial - 2) < 0.00001 && player.isFallFlying()
                && rockets(helper, player).size() == 1 && source.getCount() == 3,
                "Launch did not rise two blocks and hand off one rocket to gliding: " + (peak - initial));
        }
        helper.succeed();
    }

    private static void ordinaryJump(GameTestHelper helper) {
        for (boolean mantle : new boolean[]{false, true}) {
            Player player = wearer(helper, mantle, true);
            ItemStack source = ammo(player, 20);
            player.setOnGround(true);
            check(helper, !AeRocketeer.onInput(player, false, true) && source.getCount() == 4
                && !AeRocketeer.takingOff(player) && rockets(helper, player).isEmpty(),
                "First grounded jump reserved or spent a rocket");
            player.jumpFromGround();
            check(helper, Math.abs(player.getDeltaMovement().y - .42F) < .00001,
                "First jump replaced ordinary vanilla jump velocity");
            for (int i = 0; i < 20; i++) {
                check(helper, !AeRocketeer.onInput(player, true, true), "Holding the first jump triggered takeoff");
                player.travel(Vec3.ZERO);
            }
            check(helper, source.getCount() == 4 && !player.isFallFlying() && !AeRocketeer.takingOff(player)
                && rockets(helper, player).isEmpty(), "Ordinary first jump automatically became rocket flight");
        }
        helper.succeed();
    }

    private static void landing(GameTestHelper helper) {
        Player player = wearer(helper, false, true);
        ItemStack source = ammo(player, 40);
        player.setOnGround(true);
        check(helper, twoPresses(helper, player) && source.getCount() == 3, "Initial two-press launch refused");
        for (int i = 0; i < 20 && !player.isFallFlying(); i++) player.travel(Vec3.ZERO);
        check(helper, player.isFallFlying(), "Initial two-press launch never reached gliding");
        player.stopFallFlying();
        player.setOnGround(true);
        check(helper, twoPresses(helper, player) && source.getCount() == 2,
            "Landing let the first press fire or prevented the next two-press launch");
        helper.succeed();
    }

    private static boolean twoPresses(GameTestHelper helper, Player player) {
        double initial = player.getY();
        check(helper, !AeRocketeer.onInput(player, false, true), "First grounded press fired a rocket");
        check(helper, !AeRocketeer.onInput(player, true, true) && !AeRocketeer.onInput(player, true, false),
            "Held or released first press fired a rocket");
        check(helper, player.onGround() && player.getY() == initial,
            "Input counting required a physical jump or moved the wearer on its first press");
        return AeRocketeer.onInput(player, false, true);
    }

    private static void airbornePress(GameTestHelper helper) {
        for (boolean mantle : new boolean[]{false, true}) {
            Player player = wearer(helper, mantle, true);
            ItemStack source = ammo(player, 20);
            player.setOnGround(true);
            check(helper, !AeRocketeer.onInput(player, false, true), "First grounded press fired a rocket");
            player.jumpFromGround();
            player.travel(Vec3.ZERO);
            check(helper, !player.onGround(), "Ordinary jump never left the ground");
            AeRocketeer.onInput(player, true, false);
            Vec3 motion = player.getDeltaMovement();
            double initial = player.getY();
            check(helper, AeRocketeer.onInput(player, false, true) && player.isFallFlying()
                && source.getCount() == 3 && rockets(helper, player).size() == 1
                && !AeRocketeer.takingOff(player) && player.getDeltaMovement().equals(motion)
                && player.getY() == initial,
                "Second airborne Space press added a jump instead of starting rocket flight");
        }
        helper.succeed();
    }

    private static void expiredPress(GameTestHelper helper) {
        Player player = wearer(helper, false, true);
        ItemStack source = ammo(player, 20);
        player.setOnGround(true);
        ServerLevelData data = (ServerLevelData) helper.getLevel().getLevelData();
        long previousTime = helper.getLevel().getGameTime();
        try {
            check(helper, !AeRocketeer.onInput(player, false, true), "First press fired a rocket");
            AeRocketeer.onInput(player, true, false);
            data.setGameTime(previousTime + 8);
            check(helper, !AeRocketeer.onInput(player, false, true) && source.getCount() == 4
                && player.onGround() && !AeRocketeer.takingOff(player), "Expired pair fired a rocket");
            AeRocketeer.onInput(player, true, false);
            data.setGameTime(previousTime + 9);
            check(helper, AeRocketeer.onInput(player, false, true) && source.getCount() == 3,
                "Late first press did not start a new two-press gesture");
        } finally {
            data.setGameTime(previousTime);
        }
        helper.succeed();
    }

    private static void refusals(GameTestHelper helper) {
        Player player = wearer(helper, false, true);
        player.setOnGround(true);
        check(helper, !twoPresses(helper, player), "No-ammo launch succeeded");
        ItemStack source = ammo(player, 20);
        player.setItemSlot(EquipmentSlot.CHEST, wearer(helper, false, false).getItemBySlot(EquipmentSlot.CHEST));
        player.setOnGround(true);
        check(helper, !twoPresses(helper, player) && source.getCount() == 4,
            "Two grounded presses without Airborn consumed ammunition");
        player.setItemSlot(EquipmentSlot.CHEST, wearer(helper, true, true).getItemBySlot(EquipmentSlot.CHEST));
        AePhantomMantle.setWear(player.getItemBySlot(EquipmentSlot.CHEST), AePhantomMantle.MAX_DAMAGE - 1);
        player.setOnGround(false);
        player.startFallFlying();
        check(helper, !AeRocketeer.onInput(player, false, true) && source.getCount() == 4,
            "Spent wings consumed ammunition");
        helper.succeed();
    }

    private static void ceiling(GameTestHelper helper) {
        Player player = wearer(helper, false, true);
        ammo(player, 20);
        player.setOnGround(true);
        BlockPos roof = player.blockPosition().above(2);
        helper.getLevel().setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
        try {
            check(helper, twoPresses(helper, player), "Low-ceiling launch refused unexpectedly");
            player.travel(Vec3.ZERO);
            check(helper, player.getBoundingBox().maxY <= roof.getY() + 0.00001,
                "Two-press takeoff teleported through the ceiling");
        } finally {
            helper.getLevel().removeBlock(roof, false);
        }
        helper.succeed();
    }

    private static void removed(GameTestHelper helper) {
        Player player = wearer(helper, false, true);
        ammo(player, 20);
        player.setOnGround(true);
        check(helper, twoPresses(helper, player), "Launch never armed");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.travel(Vec3.ZERO);
        check(helper, player.getExistingDataOrNull(AeAttachments.ROCKETEER_TAKEOFF) == null
            && !player.isFallFlying() && rockets(helper, player).isEmpty(), "Removing wings left takeoff armed");
        helper.succeed();
    }

    private static void slowFalling(GameTestHelper helper) {
        Player player = wearer(helper, false, true);
        ammo(player, 20);
        player.setOnGround(true);
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
        check(helper, twoPresses(helper, player), "Slow Falling takeoff refused");
        double initial = player.getData(AeAttachments.ROCKETEER_TAKEOFF).originY();
        double peak = initial;
        for (int i = 0; i < 20 && !player.isFallFlying(); i++) {
            player.travel(Vec3.ZERO);
            peak = Math.max(peak, player.getY());
        }
        check(helper, Math.abs(peak - initial - 2) < 0.00001 && player.isFallFlying(),
            "Stationary Slow Falling gravity shortened the ascent: " + (peak - initial));
        helper.succeed();
    }

    private static Player hoverer(GameTestHelper helper) {
        Player player = wearer(helper, true, true);
        player.getItemBySlot(EquipmentSlot.CHEST).enchant(helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(AeEnchantments.AIRBORN), 4);
        player.setOnGround(false);
        player.setShiftKeyDown(true);
        player.travel(Vec3.ZERO);
        check(helper, AeAirborn.hovering(player), "The rocket case never entered hover");
        return player;
    }

    private static void hoverLift(GameTestHelper helper) {
        Player player = hoverer(helper);
        ItemStack source = ammo(player, 20);
        double initial = player.getY();
        long until = player.getData(AeAttachments.AIRBORN).until();
        check(helper, !player.tryToStartFallFlying() && !player.isFallFlying(), "Jump escaped hover into glide");
        check(helper, AeRocketeer.onInput(player, false, true) && source.getCount() == 3,
            "Hover rocket did not spend one firework");
        check(helper, !AeRocketeer.onInput(player, true, true), "Held jump spent another hover rocket");
        for (int i = 0; i < 12; i++) player.travel(Vec3.ZERO);
        check(helper, Math.abs(player.getY() - initial - 2) < 0.00001 && AeAirborn.hovering(player)
            && !player.isFallFlying() && Math.abs(player.getDeltaMovement().y) < 0.00001
            && player.getData(AeAttachments.AIRBORN).until() == until && source.getCount() == 3,
            "Rocket failed to rise two blocks and resume the same hover: " + (player.getY() - initial));
        double second = player.getY();
        check(helper, AeRocketeer.onInput(player, false, true), "Second fresh hover rocket refused");
        for (int i = 0; i < 12; i++) player.travel(Vec3.ZERO);
        check(helper, Math.abs(player.getY() - second - 2) < 0.00001 && source.getCount() == 2,
            "Second hover rocket did not lift another two blocks");
        helper.succeed();
    }

    private static void hoverCeiling(GameTestHelper helper) {
        Player player = hoverer(helper);
        ammo(player, 20);
        BlockPos roof = player.blockPosition().above(2);
        helper.getLevel().setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
        try {
            check(helper, AeRocketeer.onInput(player, false, true), "Hover lift did not arm");
            for (int i = 0; i < 12; i++) player.travel(Vec3.ZERO);
            check(helper, player.getBoundingBox().maxY <= roof.getY() + 0.00001 && AeAirborn.hovering(player)
                && player.getExistingDataOrNull(AeAttachments.ROCKETEER_HOVER_LIFT) == null,
                "Hover lift crossed a ceiling or kept pushing against it");
        } finally {
            helper.getLevel().removeBlock(roof, false);
        }
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }
}
