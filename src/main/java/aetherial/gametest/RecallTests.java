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
import net.minecraft.world.entity.item.ItemEntity;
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
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeRecall;
import aetherial.enchant.RecallState;
import aetherial.registry.AeAttachments;

public final class RecallTests {
    private RecallTests() {}

    public static void register(net.neoforged.neoforge.event.RegisterGameTestsEvent event) {
        AeGameTest.register(event, "recall_bow_crossbow_and_consumed_ammo", RecallTests::launch);
        AeGameTest.register(event, "recall_roll_once_and_drop_at_full_shooter", RecallTests::returnAtShooter);
    }

    private static void launch(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        if (enchantment.value().getMaxLevel() != 3
                || !new ItemStack(Items.BOW).supportsEnchantment(enchantment)
                || !new ItemStack(Items.CROSSBOW).supportsEnchantment(enchantment)) {
            helper.fail(Component.literal("Recall must have three levels on both ranged weapons"));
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
            List<AbstractArrow> arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class,
                new AABB(shooter.position(), shooter.position()).inflate(4.0));
            if (arrows.size() != 1 || arrows.getFirst().getData(AeAttachments.RECALL_STATE.get()).level() != 2) {
                helper.fail(Component.literal("Recall state missing from fired " + weapon.getItem()));
            }
            arrows.getFirst().discard();
        }

        Player shooter = shooter(helper);
        ItemStack weapon = new ItemStack(Items.BOW);
        weapon.enchant(enchantment, 3);
        Arrow free = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), weapon);
        free.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        AeRecall.launched(helper.getLevel(), free);
        if (free.getExistingDataOrNull(AeAttachments.RECALL_STATE.get()) != null) {
            helper.fail(Component.literal("Infinity-style unconsumed arrow gained Recall state"));
        }
        helper.succeed();
    }

    private static void returnAtShooter(GameTestHelper helper) {
        Player shooter = shooter(helper);
        ItemStack weapon = new ItemStack(Items.BOW);
        weapon.enchant(enchantment(helper), 3);
        Arrow first = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.TIPPED_ARROW), weapon);
        AeRecall.launched(helper.getLevel(), first);
        if (first.getData(AeAttachments.RECALL_STATE.get()).level() != 3) {
            helper.fail(Component.literal("Recall level not recorded on arrow"));
        }

        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess());
        first.saveWithoutId(output);
        Arrow loaded = new Arrow(EntityTypes.ARROW, helper.getLevel());
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
            output.buildResult()));
        if (loaded.getData(AeAttachments.RECALL_STATE.get()).level() != 3) {
            helper.fail(Component.literal("Recall state vanished on save/load"));
        }

        for (int slot = 0; slot < shooter.getInventory().getContainerSize(); slot++) {
            shooter.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        }
        first.getRandom().setSeed(1L);
        AeRecall.hitBlock(first, true);
        RecallState state = first.getData(AeAttachments.RECALL_STATE.get());
        if (!state.attempted() || !first.isRemoved()) {
            helper.fail(Component.literal("Recall did not return successful blocked arrow"));
        }
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(shooter.position(), shooter.position()).inflate(2.0));
        if (drops.stream().noneMatch(item -> item.getItem().is(Items.TIPPED_ARROW))) {
            helper.fail(Component.literal("full inventory did not drop returned ammo at shooter"));
        }
        AeRecall.discarded(first);
        long count = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(shooter.position(), shooter.position()).inflate(2.0)).stream()
            .filter(item -> item.getItem().is(Items.TIPPED_ARROW)).count();
        if (count != 1) {
            helper.fail(Component.literal("Recall rolled more than once"));
        }

        Arrow hit = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), weapon);
        AeRecall.launched(helper.getLevel(), hit);
        AeRecall.hitEntity(hit, shooter);
        AeRecall.discarded(hit);
        if (hit.getData(AeAttachments.RECALL_STATE.get()).attempted()) {
            helper.fail(Component.literal("arrow that hit living target counted as miss"));
        }

        IronGolem target = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(2, 2, 0));
        Arrow collision = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), weapon);
        collision.setPos(target.getX() - 1.5, target.getY() + 1.0, target.getZ());
        collision.setDeltaMovement(new Vec3(2.0, 0.0, 0.0));
        helper.getLevel().addFreshEntity(collision);
        AeRecall.launched(helper.getLevel(), collision);
        collision.tick();
        RecallState collisionState = collision.getData(AeAttachments.RECALL_STATE.get());
        if (!collisionState.hitLiving() || collisionState.attempted()) {
            helper.fail(Component.literal("real living collision triggered Recall miss roll"));
        }
        helper.succeed();
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.RECALL);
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
