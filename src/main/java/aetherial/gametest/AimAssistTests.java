package aetherial.gametest;

import java.util.List;
import java.util.function.DoubleSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeAimAssist;
import aetherial.enchant.AeAimAssistArrow;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeBacklashDice;
import aetherial.enchant.AimAssistLock;
import aetherial.enchant.AimAssistRouting;
import aetherial.integrity.AeIntegrity;
import aetherial.registry.AeAttachments;

/** Exercises the actual spawn hook, target lock, per-tick turn and terrain release. */
public final class AimAssistTests {
    private AimAssistTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "aim_assist_bow_locks_and_turns_until_terrain", AimAssistTests::bow);
        AeGameTest.register(event, "aim_assist_crossbow_locks_arrow", AimAssistTests::crossbow);
        AeGameTest.register(event, "aim_assist_respects_cone_and_cover", AimAssistTests::selection);
        AeGameTest.register(event, "aim_assist_power_extends_lock_range", AimAssistTests::powerRange);
        AeGameTest.register(event, "aim_assist_replans_after_wall_changes", AimAssistTests::route);
        AeGameTest.register(event, "aim_assist_coasts_near_target", AimAssistTests::coast);
        AeGameTest.register(event, "aim_assist_backlash_loses_lock_without_canceling_shot", AimAssistTests::backlash);
    }

    private static void bow(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        Player shooter = shooter(helper);
        IronGolem target = target(helper, 1.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(enchantment, 2);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shooter.getInventory().add(new ItemStack(Items.ARROW));

        if (!((BowItem)bow.getItem()).releaseUsing(bow, helper.getLevel(), shooter, 72000 - 20)) {
            helper.fail(Component.literal("Aim Assist bow refused a full-draw shot"));
        }
        AbstractArrow arrow = firedArrow(helper, shooter);
        if (((AeAimAssistArrow)arrow).aetherial$targetId() != target.getId()) {
            helper.fail(Component.literal("bow arrow lock " + ((AeAimAssistArrow)arrow).aetherial$targetId()
                + ", target " + target.getId() + ", selection " + AeAimAssist.target(helper.getLevel(), shooter, bow, 2)
                + ", line of sight " + shooter.hasLineOfSight(target)));
        }

        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess());
        arrow.saveWithoutId(output);
        Arrow loaded = new Arrow(EntityTypes.ARROW, helper.getLevel());
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
            output.buildResult()));
        AimAssistLock savedLock = loaded.getExistingDataOrNull(AeAttachments.AIM_ASSIST_LOCK.get());
        if (savedLock == null || !savedLock.target().equals(target.getUUID())
                || savedLock.level() != 2 || savedLock.targetId() != -1 || savedLock.coasting()) {
            helper.fail(Component.literal("arrow lost its target or saved an ephemeral entity id"));
        }

        arrow.setPos(shooter.getX(), shooter.getEyeY(), shooter.getZ() - 7.0);
        arrow.setDeltaMovement(new Vec3(0.0, 0.0, 0.3));
        arrow.tick();
        if (arrow.getDeltaMovement().x <= 0.0 || arrow.getDeltaMovement().x > 0.3 * Math.sin(Math.toRadians(4.1))) {
            helper.fail(Component.literal("bow arrow did not turn toward target at bounded speed: "
                + arrow.getDeltaMovement()));
        }

        // A single wall is now a detour, so seal the arrow into one air cell to test a real block impact.
        for (int x = 0; x <= 2; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 0; z <= 2; z++) {
                    if (x != 1 || y != 2 || z != 1) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                    }
                }
            }
        }
        BlockPos origin = helper.absolutePos(new BlockPos(1, 2, 1));
        arrow.setPos(origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5);
        arrow.setDeltaMovement(new Vec3(0.0, 0.0, 0.8));
        arrow.tick();
        if (((AeAimAssistArrow)arrow).aetherial$targetId() >= 0) {
            helper.fail(Component.literal("target remained highlighted after arrow hit terrain"));
        }
        helper.succeed();
    }

    private static void crossbow(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        Player shooter = shooter(helper);
        IronGolem target = target(helper, 1.5);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.enchant(enchantment, 3);
        crossbow.set(DataComponents.CHARGED_PROJECTILES,
            ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
        shooter.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        ((CrossbowItem)crossbow.getItem()).performShooting(helper.getLevel(), shooter,
            InteractionHand.MAIN_HAND, crossbow, 3.15F, 1.0F, null);
        AbstractArrow arrow = firedArrow(helper, shooter);
        if (((AeAimAssistArrow)arrow).aetherial$targetId() != target.getId()) {
            helper.fail(Component.literal("crossbow arrow lock " + ((AeAimAssistArrow)arrow).aetherial$targetId()
                + ", target " + target.getId() + ", selection " + AeAimAssist.target(helper.getLevel(), shooter, crossbow, 3)
                + ", line of sight " + shooter.hasLineOfSight(target)));
        }
        arrow.discard();
        helper.succeed();
    }

    private static void selection(GameTestHelper helper) {
        Player shooter = shooter(helper);
        IronGolem target = target(helper, 1.5);
        ItemStack bow = new ItemStack(Items.BOW);
        if (AeAimAssist.target(helper.getLevel(), shooter, bow, 1) != null
                || AeAimAssist.target(helper.getLevel(), shooter, bow, 2) != target) {
            helper.fail(Component.literal("Aim Assist cone target " + target.getId() + ", level I "
                + AeAimAssist.target(helper.getLevel(), shooter, bow, 1) + ", level II "
                + AeAimAssist.target(helper.getLevel(), shooter, bow, 2) + ", line of sight "
                + shooter.hasLineOfSight(target) + ", eye " + shooter.getEyePosition()
                + ", center " + target.getBoundingBox().getCenter() + ", look "
                + shooter.getViewVector(1.0F) + ", dot " + shooter.getViewVector(1.0F).normalize().dot(
                    target.getBoundingBox().getCenter().subtract(shooter.getEyePosition()).normalize())));
        }
        helper.setBlock(new BlockPos(0, 3, 1), Blocks.STONE);
        if (AeAimAssist.target(helper.getLevel(), shooter, bow, 3) != null) {
            helper.fail(Component.literal("Aim Assist locked a target behind cover"));
        }
        helper.succeed();
    }

    private static void powerRange(GameTestHelper helper) {
        Holder<Enchantment> power = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.POWER);
        for (ItemStack weapon : List.of(new ItemStack(Items.BOW), new ItemStack(Items.CROSSBOW))) {
            if (AeAimAssist.range(helper.getLevel(), weapon) != 32.0) {
                helper.fail(Component.literal("plain weapon Aim Assist range changed"));
            }
            weapon.enchant(power, 1);
            if (AeAimAssist.range(helper.getLevel(), weapon) != 36.0) {
                helper.fail(Component.literal("Power I did not extend Aim Assist range"));
            }
            weapon.enchant(power, 7);
            if (AeAimAssist.range(helper.getLevel(), weapon) != 60.0) {
                helper.fail(Component.literal("Power VII did not extend Aim Assist range"));
            }
        }
        helper.succeed();
    }

    private static void route(GameTestHelper helper) {
        Player shooter = shooter(helper);
        IronGolem target = target(helper, 1.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(enchantment(helper), 3);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shooter.getInventory().add(new ItemStack(Items.ARROW));
        ((BowItem)bow.getItem()).releaseUsing(bow, helper.getLevel(), shooter, 72000 - 20);
        AbstractArrow arrow = firedArrow(helper, shooter);
        if (((AeAimAssistArrow)arrow).aetherial$targetId() != target.getId()) {
            helper.fail(Component.literal("route test did not lock visible target at launch"));
        }
        arrow.setPos(shooter.getX(), shooter.getEyeY(), shooter.getZ());
        arrow.setDeltaMovement(0.0, 0.0, 3.0);
        target.setPos(target.getX(), target.getY(),
            helper.absolutePos(new BlockPos(0, 2, 12)).getZ() + 0.5);

        for (int x = -1; x <= 2; x++) {
            for (int y = 1; y <= 5; y++) {
                if (x != 2 || y != 3) {
                    helper.setBlock(new BlockPos(x, y, 2), Blocks.STONE);
                }
            }
        }
        Vec3 first = AimAssistRouting.waypoint(helper.getLevel(), arrow,
            target.getBoundingBox().getCenter());
        if (first == null || first.equals(target.getBoundingBox().getCenter())) {
            helper.fail(Component.literal("arrow did not plan through opening ahead of wall"));
        }
        helper.setBlock(new BlockPos(2, 3, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(0, 3, 2), Blocks.AIR);
        Vec3 replanned = AimAssistRouting.waypoint(helper.getLevel(), arrow,
            target.getBoundingBox().getCenter());
        if (replanned == null || replanned.equals(first)) {
            helper.fail(Component.literal("arrow kept stale route after opening moved: " + first
                + " -> " + replanned));
        }
        helper.setBlock(new BlockPos(0, 3, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 3, 2), Blocks.AIR);
        for (int tick = 0; tick < 12 && !arrow.isRemoved(); tick++) {
            arrow.tick();
            if (arrow.position().z > helper.absolutePos(new BlockPos(0, 2, 2)).getZ() + 1.0) {
                if (((AeAimAssistArrow)arrow).aetherial$targetId() != target.getId()) {
                    helper.fail(Component.literal("arrow lost lock while crossing wall route"));
                }
                helper.succeed();
                return;
            }
        }
        helper.fail(Component.literal("arrow did not pass wall opening: " + arrow.position()
            + ", lock " + ((AeAimAssistArrow)arrow).aetherial$targetId()));
    }

    private static void coast(GameTestHelper helper) {
        Player shooter = shooter(helper);
        IronGolem target = target(helper, 1.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(enchantment(helper), 3);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shooter.getInventory().add(new ItemStack(Items.ARROW));
        ((BowItem)bow.getItem()).releaseUsing(bow, helper.getLevel(), shooter, 72000 - 20);
        AbstractArrow arrow = firedArrow(helper, shooter);
        Vec3 center = target.getBoundingBox().getCenter();
        arrow.setPos(center.x, center.y, target.getBoundingBox().minZ - 5.0);
        arrow.setDeltaMovement(0.0, 0.0, -0.1);
        arrow.tick();
        AimAssistLock lock = arrow.getExistingDataOrNull(AeAttachments.AIM_ASSIST_LOCK.get());
        if (lock == null || !lock.coasting() || lock.targetId() != target.getId()) {
            helper.fail(Component.literal("arrow did not keep highlight during ballistic final approach"));
        }

        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess());
        arrow.saveWithoutId(output);
        Arrow loaded = new Arrow(EntityTypes.ARROW, helper.getLevel());
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
            output.buildResult()));
        AimAssistLock saved = loaded.getExistingDataOrNull(AeAttachments.AIM_ASSIST_LOCK.get());
        if (saved == null || !saved.coasting() || !saved.target().equals(target.getUUID())) {
            helper.fail(Component.literal("ballistic handoff did not survive save/load"));
        }

        target.setPos(target.getX() + 9.0, target.getY(), target.getZ());
        arrow.setDeltaMovement(0.0, 0.0, 0.8);
        arrow.tick();
        if (Math.abs(arrow.getDeltaMovement().x) > 1.0E-8) {
            helper.fail(Component.literal("arrow reacquired moving target after ballistic handoff"));
        }
        helper.succeed();
    }

    private static void backlash(GameTestHelper helper) {
        DoubleSupplier previous = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try {
            for (int level = 1; level <= 3; level++) {
                Player shooter = shooter(helper);
                target(helper, 1.5);
                ItemStack bow = new ItemStack(Items.BOW);
                bow.enchant(enchantment(helper), level);
                shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
                shooter.getInventory().add(new ItemStack(Items.ARROW));
                ((BowItem)bow.getItem()).releaseUsing(bow, helper.getLevel(), shooter, 72000 - 20);
                AbstractArrow arrow = firedArrow(helper, shooter);
                if (((AeAimAssistArrow)arrow).aetherial$targetId() >= 0
                        || AeIntegrity.on(bow).map(pool -> pool.current() >= pool.max()).orElse(true)) {
                    helper.fail(Component.literal("Aim Assist " + level
                        + " backlash canceled shot, kept lock, or did not spend integrity"));
                }
                arrow.discard();
                shooter.discard();
            }
            Player shooter = shooter(helper);
            target(helper, 1.5);
            ItemStack crossbow = new ItemStack(Items.CROSSBOW);
            crossbow.enchant(enchantment(helper), 2);
            crossbow.set(DataComponents.CHARGED_PROJECTILES,
                ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
            shooter.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
            ((CrossbowItem)crossbow.getItem()).performShooting(helper.getLevel(), shooter,
                InteractionHand.MAIN_HAND, crossbow, 3.15F, 1.0F, null);
            AbstractArrow arrow = firedArrow(helper, shooter);
            if (((AeAimAssistArrow)arrow).aetherial$targetId() >= 0
                    || AeIntegrity.on(crossbow).map(pool -> pool.current() >= pool.max()).orElse(true)) {
                helper.fail(Component.literal("crossbow Aim Assist backlash canceled shot, kept lock, or skipped drain"));
            }
            arrow.discard();
            shooter.discard();

            Player fireworksShooter = shooter(helper);
            ItemStack fireworks = new ItemStack(Items.CROSSBOW);
            fireworks.enchant(enchantment(helper), 2);
            fireworks.set(DataComponents.CHARGED_PROJECTILES,
                ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.FIREWORK_ROCKET))));
            fireworksShooter.setItemInHand(InteractionHand.MAIN_HAND, fireworks);
            ((CrossbowItem)fireworks.getItem()).performShooting(helper.getLevel(), fireworksShooter,
                InteractionHand.MAIN_HAND, fireworks, 1.6F, 1.0F, null);
            if (CrossbowItem.isCharged(fireworks)
                    || AeIntegrity.on(fireworks).map(pool -> pool.current() < pool.max()).orElse(false)) {
                helper.fail(Component.literal("Aim Assist backlash affected a crossbow firework"));
            }
        } finally {
            AeBacklashDice.hold(previous);
        }
        helper.succeed();
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        Holder<Enchantment> enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.AIM_ASSIST);
        if (enchantment.value().getMaxLevel() != 3
                || !new ItemStack(Items.BOW).supportsEnchantment(enchantment)
                || !new ItemStack(Items.CROSSBOW).supportsEnchantment(enchantment)
                || new ItemStack(Items.FISHING_ROD).supportsEnchantment(enchantment)) {
            helper.fail(Component.literal("Aim Assist definition does not cover bows and crossbows only"));
        }
        return enchantment;
    }

    private static Player shooter(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 2, 0));
        player.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        player.setXRot(0.0F);
        player.setYRot(0.0F);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private static IronGolem target(GameTestHelper helper, double xOffset) {
        IronGolem golem = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(0, 2, 3));
        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 3));
        golem.setPos(pos.getX() + xOffset, pos.getY(), pos.getZ() + 0.5);
        golem.setNoAi(true);
        return golem;
    }

    private static AbstractArrow firedArrow(GameTestHelper helper, Player shooter) {
        List<AbstractArrow> arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class,
            new AABB(shooter.position(), shooter.position()).inflate(4.0));
        if (arrows.size() != 1) {
            helper.fail(Component.literal("expected one fired arrow, found " + arrows.size()));
        }
        return arrows.getFirst();
    }
}
