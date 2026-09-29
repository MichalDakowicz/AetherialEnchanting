package aetherial.gametest;

import java.util.List;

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
import aetherial.enchant.AimAssistLock;
import aetherial.registry.AeAttachments;

/** Exercises the actual spawn hook, target lock, per-tick turn and terrain release. */
public final class AimAssistTests {
    private AimAssistTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "aim_assist_bow_locks_and_turns_until_terrain", AimAssistTests::bow);
        AeGameTest.register(event, "aim_assist_crossbow_locks_arrow", AimAssistTests::crossbow);
        AeGameTest.register(event, "aim_assist_respects_cone_and_cover", AimAssistTests::selection);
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
                + ", target " + target.getId() + ", selection " + AeAimAssist.target(helper.getLevel(), shooter, 2)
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
                || savedLock.level() != 2 || savedLock.targetId() != -1) {
            helper.fail(Component.literal("arrow lost its target or saved an ephemeral entity id"));
        }

        arrow.setDeltaMovement(new Vec3(0.0, 0.0, 0.3));
        arrow.tick();
        if (arrow.getDeltaMovement().x <= 0.0 || arrow.getDeltaMovement().x > 0.3 * Math.sin(Math.toRadians(4.1))) {
            helper.fail(Component.literal("bow arrow did not turn toward target at bounded speed: "
                + arrow.getDeltaMovement()));
        }

        // Move the arrow in front of a wall, keeping the target behind it. The outline must stop when
        // the real arrow lands, rather than persisting for its in-ground despawn timer.
        helper.setBlock(new BlockPos(0, 2, 2), Blocks.STONE);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 2, 0));
        arrow.setPos(origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 1.4);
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
                + ", target " + target.getId() + ", selection " + AeAimAssist.target(helper.getLevel(), shooter, 3)
                + ", line of sight " + shooter.hasLineOfSight(target)));
        }
        arrow.discard();
        helper.succeed();
    }

    private static void selection(GameTestHelper helper) {
        Player shooter = shooter(helper);
        IronGolem target = target(helper, 1.5);
        if (AeAimAssist.target(helper.getLevel(), shooter, 1) != null
                || AeAimAssist.target(helper.getLevel(), shooter, 2) != target) {
            helper.fail(Component.literal("Aim Assist cone target " + target.getId() + ", level I "
                + AeAimAssist.target(helper.getLevel(), shooter, 1) + ", level II "
                + AeAimAssist.target(helper.getLevel(), shooter, 2) + ", line of sight "
                + shooter.hasLineOfSight(target) + ", eye " + shooter.getEyePosition()
                + ", center " + target.getBoundingBox().getCenter() + ", look "
                + shooter.getViewVector(1.0F) + ", dot " + shooter.getViewVector(1.0F).normalize().dot(
                    target.getBoundingBox().getCenter().subtract(shooter.getEyePosition()).normalize())));
        }
        helper.setBlock(new BlockPos(0, 3, 1), Blocks.STONE);
        if (AeAimAssist.target(helper.getLevel(), shooter, 3) != null) {
            helper.fail(Component.literal("Aim Assist locked a target behind cover"));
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
