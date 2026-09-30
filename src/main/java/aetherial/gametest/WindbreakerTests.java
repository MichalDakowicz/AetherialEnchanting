package aetherial.gametest;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class WindbreakerTests {
    private WindbreakerTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "windbreaker_scales_glide_without_compounding", WindbreakerTests::glide);
        AeGameTest.register(event, "windbreaker_scales_fireworks_on_elytra_and_mantle", WindbreakerTests::rocket);
        AeGameTest.register(event, "windbreaker_leaves_unbound_and_exhausted_wings_vanilla", WindbreakerTests::excluded);
    }

    private static Player wearer(GameTestHelper helper, int level, boolean mantle) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(2, 8, 2));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack chest = new ItemStack(mantle ? Items.DIAMOND_CHESTPLATE : Items.ELYTRA);
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (mantle) {
            chest.enchant(registry.getOrThrow(AeEnchantments.PHANTOM_MANTLE), 1);
            AePhantomMantle.bind(chest, 0);
        }
        if (level > 0) chest.enchant(registry.getOrThrow(AeEnchantments.WINDBREAKER), level);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setOnGround(false);
        player.startFallFlying();
        player.setXRot(0);
        player.setYRot(0);
        return player;
    }

    private static void glide(GameTestHelper helper) {
        for (int level = 1; level <= 3; level++) {
            double scale = 1 + 0.2 * level;
            Player plain = wearer(helper, 0, false);
            Player fast = wearer(helper, level, false);
            plain.setDeltaMovement(0, 0, 0.4);
            fast.setDeltaMovement(0, 0, 0.4 * scale);
            for (int i = 0; i < 10; i++) {
                plain.travel(Vec3.ZERO);
                fast.travel(Vec3.ZERO);
                near(helper, plain.getDeltaMovement().scale(scale), fast.getDeltaMovement(), "Glide compounded or lost bonus");
            }
        }
        helper.succeed();
    }

    private static void rocket(GameTestHelper helper) {
        for (boolean mantle : new boolean[]{false, true}) {
            for (int level = 1; level <= 3; level++) {
                Player plain = wearer(helper, 0, mantle);
                Player fast = wearer(helper, level, mantle);
                FireworkRocketEntity ordinary = new FireworkRocketEntity(helper.getLevel(), new ItemStack(Items.FIREWORK_ROCKET), plain);
                FireworkRocketEntity enchanted = new FireworkRocketEntity(helper.getLevel(), new ItemStack(Items.FIREWORK_ROCKET), fast);
                ordinary.tick();
                enchanted.tick();
                near(helper, plain.getDeltaMovement().scale(1 + 0.2 * level), fast.getDeltaMovement(), "Firework speed bonus wrong");
            }
        }
        helper.succeed();
    }

    private static void excluded(GameTestHelper helper) {
        Player player = wearer(helper, 3, true);
        AePhantomMantle.setWear(player.getItemBySlot(EquipmentSlot.CHEST), AePhantomMantle.MAX_DAMAGE - 1);
        if (aetherial.enchant.AeWindbreaker.multiplier(player) != 1) helper.fail("Spent mantle accelerated");
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        player.getItemBySlot(EquipmentSlot.CHEST).enchant(helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(AeEnchantments.WINDBREAKER), 3);
        if (aetherial.enchant.AeWindbreaker.multiplier(player) != 1) helper.fail("Unbound chestplate accelerated");
        helper.succeed();
    }

    private static void near(GameTestHelper helper, Vec3 expected, Vec3 actual, String message) {
        if (expected.distanceTo(actual) > 0.000001) helper.fail(message + ": expected " + expected + ", got " + actual);
    }
}
