package aetherial.gametest;

import aetherial.enchant.AeAirborn;
import aetherial.enchant.AeBacklashDice;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.enchant.AeRocketeer;
import aetherial.enchant.AirbornRules;
import aetherial.integrity.AeIntegrity;
import aetherial.registry.AeAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class AirbornTests {
    private AirbornTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "airborn_removes_only_airborne_mining_penalty", AirbornTests::mining);
        AeGameTest.register(event, "airborn_brakes_into_hover_with_steering_and_keeps_fall_distance", AirbornTests::hover);
        AeGameTest.register(event, "airborn_backlash_starts_short_hover_and_spends_integrity", AirbornTests::backlash);
        AeGameTest.register(event, "airborn_hover_recharges_in_midair_after_five_seconds", AirbornTests::recharge);
        AeGameTest.register(event, "airborn_hover_works_after_landing_and_immediate_takeoff_when_recharged", AirbornTests::landing);
        AeGameTest.register(event, "airborn_hover_release_resumes_elytra_and_mantle_gliding", AirbornTests::releaseGlide);
        AeGameTest.register(event, "airborn_hover_expiry_resumes_gliding_with_crouch_held", AirbornTests::expiryGlide);
        AeGameTest.register(event, "airborn_hover_exit_requires_usable_wings", AirbornTests::unusableWings);
    }

    private static Player wearer(GameTestHelper helper, int level) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos position = helper.absolutePos(new BlockPos(2, 5, 2));
        player.setPos(position.getX() + 0.5, position.getY(), position.getZ() + 0.5);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.AIRBORN), level);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setOnGround(false);
        return player;
    }

    private static void mining(GameTestHelper helper) {
        Player player = wearer(helper, 1);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_PICKAXE));
        var stone = Blocks.STONE.defaultBlockState();
        float enchanted = player.getDestroySpeed(stone, player.blockPosition());
        player.setOnGround(true);
        float grounded = player.getDestroySpeed(stone, player.blockPosition());
        player.setOnGround(false);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        float ordinary = player.getDestroySpeed(stone, player.blockPosition());
        check(helper, Math.abs(enchanted - grounded) < 0.001 && Math.abs(ordinary * 5 - grounded) < 0.001,
            "Airborn did not remove precisely the airborne penalty");
        helper.succeed();
    }

    private static void hover(GameTestHelper helper) {
        Player player = wearer(helper, 4);
        player.fallDistance = 8;
        player.setShiftKeyDown(true);
        player.setDeltaMovement(0, -1, 0);
        double initial = player.getY();
        for (int i = 0; i < 12; i++) player.travel(new Vec3(1, 0, 0));
        check(helper, AeAirborn.hovering(player) && Math.abs(player.getDeltaMovement().y) < 0.01
            && initial - player.getY() < 1.1 && player.getDeltaMovement().x > 0 && player.fallDistance >= 8,
            "Hover failed to brake, steer, or retain fall distance");
        player.setShiftKeyDown(false);
        player.travel(Vec3.ZERO);
        check(helper, !player.isFallFlying(), "Plain chestplate started gliding when hover ended");
        player.setShiftKeyDown(true);
        player.travel(Vec3.ZERO);
        check(helper, !AeAirborn.hovering(player), "Releasing crouch recharged an airborne hover");
        player.setOnGround(true);
        AeAirborn.beforeTravel(player);
        check(helper, player.getData(AeAttachments.AIRBORN).readyAt() > player.level().getGameTime(),
            "Landing bypassed the hover cooldown");
        helper.succeed();
    }

    private static void backlash(GameTestHelper helper) {
        Player player = wearer(helper, 2);
        var previous = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try {
            player.setShiftKeyDown(true);
            player.travel(Vec3.ZERO);
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            AirbornRules.State marked = player.getData(AeAttachments.AIRBORN);
            check(helper, AeAirborn.hovering(player) && marked.unsafeExit()
                && marked.until() == player.level().getGameTime() + 20
                && AeIntegrity.on(chest).orElseThrow().current() < AeIntegrity.on(chest).orElseThrow().max(),
                "Backlash did not start a shortened hover and spend integrity");
            player.setShiftKeyDown(false);
            player.travel(Vec3.ZERO);
            check(helper, !AeAirborn.hovering(player) && !player.isFallFlying()
                && player.getData(AeAttachments.AIRBORN).readyAt() == player.level().getGameTime()
                    + AirbornRules.COOLDOWN_TICKS,
                "Backlashing hover did not end in a falling exit with five-second recharge");
        } finally {
            AeBacklashDice.hold(previous);
        }
        helper.succeed();
    }

    private static void recharge(GameTestHelper helper) {
        Player player = wearer(helper, 4);
        ServerLevelData data = (ServerLevelData) helper.getLevel().getLevelData();
        long previousTime = helper.getLevel().getGameTime();
        try {
            player.setShiftKeyDown(true);
            player.travel(Vec3.ZERO);
            check(helper, AeAirborn.hovering(player), "First hover did not activate");
            data.setGameTime(previousTime + 120);
            player.travel(Vec3.ZERO);
            check(helper, !AeAirborn.hovering(player), "Hover outlived its six-second duration");
            player.setShiftKeyDown(false);
            player.travel(Vec3.ZERO);
            data.setGameTime(previousTime + 219);
            player.setShiftKeyDown(true);
            player.travel(Vec3.ZERO);
            check(helper, !AeAirborn.hovering(player), "Hover recharged before five seconds elapsed");
            player.setShiftKeyDown(false);
            player.travel(Vec3.ZERO);
            data.setGameTime(previousTime + 220);
            player.setShiftKeyDown(true);
            player.travel(Vec3.ZERO);
            check(helper, AeAirborn.hovering(player) && !player.onGround(), "Hover did not recharge in midair");
        } finally {
            data.setGameTime(previousTime);
        }
        helper.succeed();
    }

    private static void landing(GameTestHelper helper) {
        Player player = wearer(helper, 4);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        chest.enchant(registry.getOrThrow(AeEnchantments.ROCKETEER), 1);
        chest.enchant(registry.getOrThrow(AeEnchantments.PHANTOM_MANTLE), 1);
        AePhantomMantle.bind(chest, 0);
        player.getInventory().setItem(20, new ItemStack(Items.FIREWORK_ROCKET, 2));
        ServerLevelData data = (ServerLevelData) helper.getLevel().getLevelData();
        long previousTime = helper.getLevel().getGameTime();
        BlockPos floor = player.blockPosition().below();
        helper.getLevel().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        try {
            player.setShiftKeyDown(true);
            player.travel(Vec3.ZERO);
            check(helper, AeAirborn.hovering(player), "Initial hover never activated");
            // Land while hover is still active. No subsequent grounded travel tick can rescue its state.
            player.setPos(player.getX(), floor.getY() + 1.05, player.getZ());
            player.setDeltaMovement(0, -0.2, 0);
            player.travel(Vec3.ZERO);
            check(helper, player.onGround() && !player.isFallFlying() && player.getData(AeAttachments.AIRBORN).until() == 0,
                "Collision landing did not end hover and start its cooldown");
            player.setShiftKeyDown(false);
            player.travel(Vec3.ZERO);
            data.setGameTime(previousTime + 100);
            check(helper, !AeRocketeer.onInput(player, false, true), "First grounded jump fired a rocket");
            player.jumpFromGround();
            player.travel(Vec3.ZERO);
            AeRocketeer.onInput(player, true, false);
            check(helper, AeRocketeer.onInput(player, false, true) && !player.onGround(),
                "Second airborne Space press did not start rocket flight after landing");
            player.setShiftKeyDown(true);
            player.travel(Vec3.ZERO);
            check(helper, AeAirborn.hovering(player), "Hover did not recharge after landing and immediate takeoff");
        } finally {
            data.setGameTime(previousTime);
            helper.getLevel().removeBlock(floor, false);
        }
        helper.succeed();
    }

    private static Player wingedWearer(GameTestHelper helper, boolean mantle) {
        Player player = wearer(helper, 2);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (mantle) {
            chest.enchant(registry.getOrThrow(AeEnchantments.PHANTOM_MANTLE), 1);
            AePhantomMantle.bind(chest, 0);
        } else {
            chest = new ItemStack(Items.ELYTRA);
            chest.enchant(registry.getOrThrow(AeEnchantments.AIRBORN), 2);
            player.setItemSlot(EquipmentSlot.CHEST, chest);
        }
        // Equipment attributes refresh during a normal tick; keep the subsequent flight test in open air.
        Vec3 position = player.position();
        player.tick();
        player.setPos(position);
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(false);
        player.startFallFlying();
        player.setShiftKeyDown(true);
        player.travel(Vec3.ZERO);
        check(helper, AeAirborn.hovering(player) && !player.isFallFlying(), "Glide did not transition into hover");
        return player;
    }

    private static void releaseGlide(GameTestHelper helper) {
        for (boolean mantle : new boolean[]{false, true}) {
            Player player = wingedWearer(helper, mantle);
            player.setShiftKeyDown(false);
            // Exercise both common travel and the exit check used by accepted server move packets.
            if (mantle) AeAirborn.afterTravel(player);
            else player.travel(Vec3.ZERO);
            check(helper, player.isFallFlying() && !AeAirborn.hovering(player)
                && player.getData(AeAttachments.AIRBORN).readyAt() == player.level().getGameTime() + AirbornRules.COOLDOWN_TICKS,
                "Releasing hover did not resume gliding and start recharge");
            player.setShiftKeyDown(true);
            player.travel(Vec3.ZERO);
            check(helper, player.isFallFlying() && !AeAirborn.hovering(player), "Cooldown crouch stopped resumed glide");
        }
        helper.succeed();
    }

    private static void expiryGlide(GameTestHelper helper) {
        ServerLevelData data = (ServerLevelData) helper.getLevel().getLevelData();
        long previousTime = helper.getLevel().getGameTime();
        try {
            Player elytra = wingedWearer(helper, false);
            Player mantle = wingedWearer(helper, true);
            data.setGameTime(previousTime + 40);
            for (Player player : new Player[]{elytra, mantle}) {
                player.travel(Vec3.ZERO);
                check(helper, player.isShiftKeyDown() && player.isFallFlying() && !AeAirborn.hovering(player)
                    && player.getData(AeAttachments.AIRBORN).readyAt() == previousTime + 140,
                    "Hover expiry did not resume gliding with crouch still held");
            }
        } finally {
            data.setGameTime(previousTime);
        }
        helper.succeed();
    }

    private static void unusableWings(GameTestHelper helper) {
        for (boolean mantle : new boolean[]{false, true}) {
            Player player = wingedWearer(helper, mantle);
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (mantle) AePhantomMantle.setWear(chest, AePhantomMantle.MAX_DAMAGE - 1);
            else chest.setDamageValue(chest.getMaxDamage() - 1);
            player.setShiftKeyDown(false);
            player.travel(Vec3.ZERO);
            check(helper, !player.isFallFlying() && !AeAirborn.hovering(player), "Unusable wings resumed gliding");
        }
        Player removed = wingedWearer(helper, false);
        removed.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        removed.setShiftKeyDown(false);
        AeAirborn.afterTravel(removed);
        check(helper, !removed.isFallFlying(), "Removed wings resumed gliding");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }
}
