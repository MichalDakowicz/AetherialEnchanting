package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeBacklashDice;
import aetherial.enchant.AeRecall;
import aetherial.enchant.AeRicochet;
import aetherial.integrity.AeIntegrity;
import aetherial.enchant.RicochetState;
import aetherial.registry.AeAttachments;
import aetherial.registry.AeDataComponents;
import aetherial.mixin.AbstractArrowDamageAccessor;

public final class RicochetTests {
    private RicochetTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "ricochet_bow_and_crossbow_launch", RicochetTests::launch);
        AeGameTest.register(event, "ricochet_block_and_mob_keep_damage_and_limit", RicochetTests::bounces);
        AeGameTest.register(event, "ricochet_real_block_collision", RicochetTests::realBlock);
        AeGameTest.register(event, "ricochet_real_mob_collision", RicochetTests::realMob);
        AeGameTest.register(event, "ricochet_first_eligible_redirect_backlash_ends_chain",
            RicochetTests::backlash);
        AeGameTest.register(event, "ricochet_reload_charges_original_weapon", RicochetTests::reloadedWeapon);
        AeGameTest.register(event, "ricochet_identical_bows_offhand_pays_offhand", RicochetTests::offhandSource);
    }

    private static void launch(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        if (enchantment.value().getMaxLevel() != 3
                || !new ItemStack(Items.BOW).supportsEnchantment(enchantment)
                || !new ItemStack(Items.CROSSBOW).supportsEnchantment(enchantment)) {
            helper.fail(Component.literal("Ricochet must have three levels on both ranged weapons"));
        }
        for (boolean crossbow : new boolean[]{false, true}) {
            Player shooter = shooter(helper);
            ItemStack weapon = new ItemStack(crossbow ? Items.CROSSBOW : Items.BOW);
            weapon.enchant(enchantment, 2);
            shooter.setItemInHand(InteractionHand.MAIN_HAND, weapon);
            if (crossbow) {
                weapon.set(DataComponents.CHARGED_PROJECTILES,
                    ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
                ((CrossbowItem)weapon.getItem()).performShooting(helper.getLevel(), shooter,
                    InteractionHand.MAIN_HAND, weapon, 3.15F, 1.0F, null);
            } else {
                shooter.getInventory().add(new ItemStack(Items.ARROW));
                ((BowItem)weapon.getItem()).releaseUsing(weapon, helper.getLevel(), shooter, 72000 - 20);
            }
            List<AbstractArrow> arrows = nearby(helper, shooter.position());
            RicochetState state = arrows.isEmpty() ? null : arrows.getFirst().getData(AeAttachments.RICOCHET_STATE.get());
            if (arrows.size() != 1 || state == null || state.level() != 2 || state.remaining() != 2
                    || state.weaponId().isEmpty()) {
                helper.fail(Component.literal("Ricochet launch state missing from " + weapon.getItem()));
            }
            arrows.getFirst().discard();
        }
        helper.succeed();
    }

    private static void bounces(GameTestHelper helper) {
        Player shooter = shooter(helper);
        ItemStack weapon = new ItemStack(Items.BOW);
        weapon.enchant(enchantment(helper), 3);
        weapon.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.RECALL), 3);
        IronGolem firstTarget = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(2, 2, 2));
        IronGolem secondTarget = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(4, 2, 2));
        Arrow original = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), weapon);
        original.setBaseDamage(7.0);
        AeRicochet.launched(helper.getLevel(), original);
        AeRecall.launched(helper.getLevel(), original);
        Vec3 impact = firstTarget.position().add(-1.0, 1.0, 0.0);
        BlockHitResult block = new BlockHitResult(impact, Direction.WEST,
            BlockPos.containing(impact), false);
        if (!AeRicochet.hitBlock(original, block, 3.0) || !original.isRemoved()) {
            helper.fail(Component.literal("Ricochet failed block-to-mob bounce"));
        }
        List<AbstractArrow> arrows = nearby(helper, impact);
        if (arrows.size() != 1) {
            helper.fail(Component.literal("Ricochet did not spawn one successor arrow"));
        }
        AbstractArrow next = arrows.getFirst();
        if (next.getData(AeAttachments.RICOCHET_STATE.get()).remaining() != 2
                || Math.abs(((AbstractArrowDamageAccessor)next).aetherial$getBaseDamage() - 7.0) > 0.001
                || Math.abs(next.getDeltaMovement().length() - 3.0) > 0.1
                || next.getData(AeAttachments.RECALL_STATE.get()).attempted()) {
            helper.fail(Component.literal("Ricochet lost damage, speed, remaining bounces or Recall state"));
        }
        if (!AeRicochet.hitLiving(next, firstTarget, firstTarget.position().add(0, 1, 0), 3.0)) {
            helper.fail(Component.literal("Ricochet failed mob-to-mob bounce"));
        }
        arrows = nearby(helper, firstTarget.position());
        if (arrows.size() != 1 || arrows.getFirst().getData(AeAttachments.RICOCHET_STATE.get()).remaining() != 1) {
            helper.fail(Component.literal("Ricochet mob bounce did not decrement count"));
        }
        AbstractArrow third = arrows.getFirst();
        third.setData(AeAttachments.RICOCHET_STATE.get(), new RicochetState(3, 0));
        if (AeRicochet.hitLiving(third, secondTarget, secondTarget.position(), 3.0)) {
            helper.fail(Component.literal("Ricochet exceeded bounce limit"));
        }
        third.discard();
        helper.succeed();
    }

    private static void realBlock(GameTestHelper helper) {
        Player shooter = shooter(helper);
        ItemStack weapon = new ItemStack(Items.BOW);
        weapon.enchant(enchantment(helper), 1);
        helper.setBlock(new BlockPos(2, 2, 0), Blocks.STONE);
        helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 2));
        Arrow original = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), weapon);
        BlockPos start = helper.absolutePos(new BlockPos(1, 2, 0));
        original.setPos(start.getX() + 0.5, start.getY() + 0.5, start.getZ() + 0.5);
        original.setDeltaMovement(new Vec3(2.0, 0.0, 0.0));
        helper.getLevel().addFreshEntity(original);
        AeRicochet.launched(helper.getLevel(), original);
        original.tick();
        List<AbstractArrow> arrows = nearby(helper, original.position());
        if (!original.isRemoved() || arrows.size() != 1
                || arrows.getFirst().getData(AeAttachments.RICOCHET_STATE.get()).remaining() != 0) {
            helper.fail(Component.literal("real block impact did not trigger one Ricochet bounce"));
        }
        arrows.getFirst().discard();
        helper.succeed();
    }

    private static void realMob(GameTestHelper helper) {
        Player shooter = shooter(helper);
        ItemStack weapon = new ItemStack(Items.BOW);
        weapon.enchant(enchantment(helper), 1);
        helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(2, 2, 0));
        helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(2, 2, 3));
        Arrow original = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), weapon);
        BlockPos start = helper.absolutePos(new BlockPos(1, 2, 0));
        original.setPos(start.getX() + 0.5, start.getY() + 1.0, start.getZ() + 0.5);
        original.setDeltaMovement(new Vec3(2.0, 0.0, 0.0));
        helper.getLevel().addFreshEntity(original);
        AeRicochet.launched(helper.getLevel(), original);
        original.tick();
        List<AbstractArrow> arrows = nearby(helper, original.position());
        if (!original.isRemoved() || arrows.size() != 1
                || arrows.getFirst().getData(AeAttachments.RICOCHET_STATE.get()).remaining() != 0) {
            helper.fail(Component.literal("real mob impact did not trigger one Ricochet bounce"));
        }
        arrows.getFirst().discard();
        helper.succeed();
    }

    private static void backlash(GameTestHelper helper) {
        Player shooter = shooter(helper);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(enchantment(helper), 2);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        IronGolem target = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(2, 2, 2));
        AeRicochet.markFiringWeapon(helper.getLevel(), bow);
        Arrow arrow = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), bow);
        AeRicochet.launched(helper.getLevel(), arrow);
        Vec3 impact = target.position().add(-1.0, 1.0, 0.0);
        BlockHitResult block = new BlockHitResult(impact, Direction.WEST, BlockPos.containing(impact), false);
        var previous = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try {
            if (AeRicochet.hitBlock(arrow, block, 3.0) || arrow.isRemoved()
                    || arrow.getData(AeAttachments.RICOCHET_STATE.get()).remaining() != 0
                    || AeIntegrity.on(bow).map(pool -> pool.current() >= pool.max()).orElse(true)) {
                helper.fail(Component.literal("first eligible Ricochet failure redirected or skipped its cost"));
            }
            if (AeRicochet.hitBlock(arrow, block, 3.0)) {
                helper.fail(Component.literal("failed Ricochet chain redirected on a later impact"));
            }
        } finally {
            AeBacklashDice.hold(previous);
        }
        helper.succeed();
    }

    private static void reloadedWeapon(GameTestHelper helper) {
        Player shooter = shooter(helper);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(enchantment(helper), 2);
        AeIntegrity.ensurePool(bow, 20);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        AeRicochet.markFiringWeapon(helper.getLevel(), bow);
        Arrow original = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), bow);
        AeRicochet.launched(helper.getLevel(), original);
        RicochetState initial = original.getExistingDataOrNull(AeAttachments.RICOCHET_STATE.get());
        if (initial == null || initial.weaponId().isEmpty()
                || !initial.weaponId().get().equals(bow.get(AeDataComponents.RICOCHET_WEAPON_ID.get()))) {
            helper.fail(Component.literal("Ricochet did not mark its firing bow with a saved identity"));
        }

        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess());
        original.saveWithoutId(output);
        var savedTag = output.buildResult();
        Arrow loaded = new Arrow(EntityTypes.ARROW, helper.getLevel());
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
            savedTag));
        // Mock players are not in the level's UUID index; restore the same owner explicitly.
        loaded.setOwner(shooter);
        RicochetState saved = loaded.getExistingDataOrNull(AeAttachments.RICOCHET_STATE.get());
        if (saved == null || !saved.equals(initial)) {
            helper.fail(Component.literal("Ricochet firing-weapon identity did not survive arrow save/load"));
        }

        ItemStack decoy = new ItemStack(Items.BOW);
        decoy.enchant(enchantment(helper), 2);
        AeIntegrity.ensurePool(decoy, 20);
        shooter.getInventory().setItem(5, bow);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, decoy);
        IronGolem target = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(2, 2, 2));
        Vec3 impact = target.position().add(-1.0, 1.0, 0.0);
        BlockHitResult block = new BlockHitResult(impact, Direction.WEST, BlockPos.containing(impact), false);
        var previous = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try {
            if (AeRicochet.hitBlock(loaded, block, 3.0)
                    || loaded.getData(AeAttachments.RICOCHET_STATE.get()).remaining() != 0
                    || AeIntegrity.on(bow).orElseThrow().current() != 19
                    || AeIntegrity.on(decoy).orElseThrow().current() != 20) {
                helper.fail(Component.literal("reloaded Ricochet arrow did not charge only its original bow"));
            }

            shooter.getInventory().setItem(5, ItemStack.EMPTY);
            Arrow orphan = new Arrow(EntityTypes.ARROW, helper.getLevel());
            orphan.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
                savedTag));
            orphan.setOwner(shooter);
            if (AeRicochet.hitBlock(orphan, block, 3.0)
                    || AeIntegrity.on(decoy).orElseThrow().current() != 20
                    || AeIntegrity.on(bow).orElseThrow().current() != 19
                    || AeIntegrity.on(orphan.getWeaponItem()).orElseThrow().current() != 19) {
                helper.fail(Component.literal("orphan Ricochet arrow charged a same-type bow instead of its snapshot"));
            }
        } finally {
            AeBacklashDice.hold(previous);
        }
        helper.succeed();
    }

    private static void offhandSource(GameTestHelper helper) {
        Player shooter = shooter(helper);
        ItemStack main = new ItemStack(Items.BOW);
        ItemStack off = new ItemStack(Items.BOW);
        main.enchant(enchantment(helper), 2);
        off.enchant(enchantment(helper), 2);
        AeIntegrity.ensurePool(main, 20);
        AeIntegrity.ensurePool(off, 20);
        if (!ItemStack.isSameItemSameComponents(main, off)) {
            helper.fail(Component.literal("offhand Ricochet fixture bows were not identical"));
        }
        shooter.setItemInHand(InteractionHand.MAIN_HAND, main);
        shooter.setItemInHand(InteractionHand.OFF_HAND, off);
        shooter.getInventory().add(new ItemStack(Items.ARROW));
        ((BowItem)off.getItem()).releaseUsing(off, helper.getLevel(), shooter, 72000 - 20);
        List<AbstractArrow> arrows = nearby(helper, shooter.position());
        if (arrows.size() != 1) {
            helper.fail(Component.literal("offhand Ricochet shot did not spawn one arrow"));
        }
        AbstractArrow arrow = arrows.getFirst();
        RicochetState state = arrow.getExistingDataOrNull(AeAttachments.RICOCHET_STATE.get());
        if (state == null || state.weaponId().isEmpty()
                || !state.weaponId().get().equals(off.get(AeDataComponents.RICOCHET_WEAPON_ID.get()))
                || main.has(AeDataComponents.RICOCHET_WEAPON_ID.get())) {
            helper.fail(Component.literal("Ricochet tagged a hand other than the firing offhand"));
        }

        IronGolem target = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(2, 2, 2));
        Vec3 impact = target.position().add(-1.0, 1.0, 0.0);
        BlockHitResult block = new BlockHitResult(impact, Direction.WEST, BlockPos.containing(impact), false);
        var previous = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try {
            if (AeRicochet.hitBlock(arrow, block, 3.0)
                    || AeIntegrity.on(main).orElseThrow().current() != 20
                    || AeIntegrity.on(off).orElseThrow().current() != 19) {
                helper.fail(Component.literal("Ricochet offhand shot charged the wrong identical bow"));
            }
        } finally {
            AeBacklashDice.hold(previous);
        }
        arrow.discard();
        helper.succeed();
    }

    private static List<AbstractArrow> nearby(GameTestHelper helper, Vec3 center) {
        return helper.getLevel().getEntitiesOfClass(AbstractArrow.class, new AABB(center, center).inflate(6.0));
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.RICOCHET);
    }

    private static Player shooter(GameTestHelper helper) {
        Player shooter = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 2, 0));
        shooter.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        shooter.setXRot(0.0F);
        shooter.setYRot(0.0F);
        return shooter;
    }
}
