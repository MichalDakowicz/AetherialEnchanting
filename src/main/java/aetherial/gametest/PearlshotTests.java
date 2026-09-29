package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;

/** Real item release tests catch ammo draw, projectile replacement and combined volleys. */
public final class PearlshotTests {
    private PearlshotTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "pearlshot_bow_needs_arrow_but_keeps_it", PearlshotTests::bow);
        AeGameTest.register(event, "pearlshot_crossbow_fires_arrow_and_pearl", PearlshotTests::crossbow);
    }

    private static void bow(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        if (enchantment.value().getMaxLevel() != 1
                || !new ItemStack(Items.BOW).supportsEnchantment(enchantment)
                || !new ItemStack(Items.CROSSBOW).supportsEnchantment(enchantment)) {
            helper.fail(Component.literal("Pearlshot must have one level on bows and crossbows"));
        }
        Player shooter = shooter(helper);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(enchantment, 1);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shooter.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ENDER_PEARL, 2));
        if (((BowItem)bow.getItem()).releaseUsing(bow, helper.getLevel(), shooter, 72000 - 20)
                || shooter.getOffhandItem().getCount() != 2) {
            helper.fail(Component.literal("Pearlshot bow fired without an available arrow"));
        }
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.setPos(shooter.position());
        creative.setShiftKeyDown(true);
        creative.setItemInHand(InteractionHand.MAIN_HAND, bow.copy());
        creative.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ENDER_PEARL));
        if (((BowItem)bow.getItem()).releaseUsing(creative.getMainHandItem(), helper.getLevel(),
                creative, 72000 - 20)) {
            helper.fail(Component.literal("Pearlshot creative bow bypassed real-arrow requirement"));
        }
        shooter.getInventory().add(new ItemStack(Items.ARROW, 2));
        int before = shooter.getInventory().countItem(Items.ARROW);
        if (!((BowItem)bow.getItem()).releaseUsing(bow, helper.getLevel(), shooter, 72000 - 20)) {
            helper.fail(Component.literal("Pearlshot bow shot was refused"));
        }
        if (shooter.getInventory().countItem(Items.ARROW) != before
                || shooter.getOffhandItem().getCount() != 1) {
            helper.fail(Component.literal("Pearlshot bow ammo cost wrong"));
        }
        AABB near = new AABB(shooter.position(), shooter.position()).inflate(4.0);
        if (!helper.getLevel().getEntitiesOfClass(AbstractArrow.class, near).isEmpty()) {
            helper.fail(Component.literal("Pearlshot bow also fired an arrow"));
        }
        List<ThrownEnderpearl> pearls = helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, near);
        if (pearls.size() != 1 || Math.abs(pearls.getFirst().getDeltaMovement().length() - 3.0) > 0.1) {
            helper.fail(Component.literal("Pearlshot bow pearl missing or wrong speed"));
        }
        pearls.getFirst().discard();
        helper.succeed();
    }

    private static void crossbow(GameTestHelper helper) {
        Player shooter = shooter(helper);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.enchant(enchantment(helper), 1);
        crossbow.set(DataComponents.CHARGED_PROJECTILES,
            ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
        shooter.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        shooter.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ENDER_PEARL, 2));
        ((CrossbowItem)crossbow.getItem()).performShooting(helper.getLevel(), shooter,
            InteractionHand.MAIN_HAND, crossbow, 3.15F, 1.0F, null);
        AABB near = new AABB(shooter.position(), shooter.position()).inflate(4.0);
        List<AbstractArrow> arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class, near);
        List<ThrownEnderpearl> pearls = helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, near);
        if (arrows.size() != 1 || pearls.size() != 1 || shooter.getOffhandItem().getCount() != 1
                || Math.abs(pearls.getFirst().getDeltaMovement().length()
                    - arrows.getFirst().getDeltaMovement().length()) > 0.1) {
            helper.fail(Component.literal("Pearlshot crossbow failed to fire arrow and matching-speed pearl"));
        }
        arrows.getFirst().discard();
        pearls.getFirst().discard();
        crossbow.set(DataComponents.CHARGED_PROJECTILES,
            ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.FIREWORK_ROCKET))));
        ((CrossbowItem)crossbow.getItem()).performShooting(helper.getLevel(), shooter,
            InteractionHand.MAIN_HAND, crossbow, 1.6F, 1.0F, null);
        if (!helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, near).isEmpty()
                || shooter.getOffhandItem().getCount() != 1) {
            helper.fail(Component.literal("Pearlshot added pearl to firework-only shot"));
        }
        helper.succeed();
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.PEARLSHOT);
    }

    private static Player shooter(GameTestHelper helper) {
        Player shooter = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 2, 0));
        shooter.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        shooter.setXRot(0.0F);
        shooter.setYRot(0.0F);
        shooter.setShiftKeyDown(true);
        return shooter;
    }
}
