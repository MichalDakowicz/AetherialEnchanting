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

import aetherial.enchant.AeEnchantments;
import aetherial.registry.AeAttachments;

/** Checks the actual weapon launch and water physics; a registry-only test would miss the mixin path. */
public final class BubblestreamTests {
    private BubblestreamTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "bubblestream_bow_and_crossbow_keep_air_drag_in_water",
            BubblestreamTests::flight);
    }

    private static void flight(GameTestHelper helper) {
        Holder<Enchantment> enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.BUBBLESTREAM);
        if (enchantment.value().getMaxLevel() != 1
                || !new ItemStack(Items.BOW).supportsEnchantment(enchantment)
                || !new ItemStack(Items.CROSSBOW).supportsEnchantment(enchantment)) {
            helper.fail(Component.literal("Bubblestream is not single-level on both ranged weapons"));
        }

        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 1; z <= 5; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }

        checkShot(helper, enchantment, false, true);
        checkShot(helper, enchantment, true, true);
        checkShot(helper, enchantment, false, false);
        helper.succeed();
    }

    private static void checkShot(GameTestHelper helper, Holder<Enchantment> enchantment,
                                  boolean crossbow, boolean enchanted) {
        Player shooter = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 2, 0));
        shooter.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        shooter.setXRot(0.0F);
        shooter.setYRot(0.0F);
        ItemStack weapon = new ItemStack(crossbow ? Items.CROSSBOW : Items.BOW);
        if (enchanted) {
            weapon.enchant(enchantment, 1);
        }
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
        if (arrows.size() != 1) {
            helper.fail(Component.literal("expected one Bubblestream test arrow, found " + arrows.size()));
        }
        AbstractArrow arrow = arrows.getFirst();
        boolean marked = arrow.getData(AeAttachments.BUBBLESTREAM_ARROW.get());
        if (marked != enchanted) {
            helper.fail(Component.literal("Bubblestream launch flag wrong for " + weapon.getItem()));
        }

        if (enchanted) {
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess());
            arrow.saveWithoutId(output);
            Arrow loaded = new Arrow(EntityTypes.ARROW, helper.getLevel());
            loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
                output.buildResult()));
            if (!loaded.getData(AeAttachments.BUBBLESTREAM_ARROW.get())) {
                helper.fail(Component.literal("Bubblestream flag vanished on save/load"));
            }
        }

        BlockPos pool = helper.absolutePos(new BlockPos(2, 2, 2));
        arrow.setPos(pool.getX() + 0.5, pool.getY() + 0.5, pool.getZ() + 0.5);
        arrow.setDeltaMovement(new Vec3(0.0, 0.0, 0.2));
        for (int i = 0; i < 3 && !arrow.isInWater(); i++) {
            arrow.tick();
        }
        if (!arrow.isInWater()) {
            helper.fail(Component.literal("Bubblestream test arrow never entered water"));
        }
        arrow.setDeltaMovement(new Vec3(0.0, 0.0, 0.2));
        arrow.tick();
        double expected = enchanted ? 0.2 * 0.99 : 0.2 * 0.6;
        if (Math.abs(arrow.getDeltaMovement().z - expected) > 0.001) {
            helper.fail(Component.literal("underwater arrow drag: expected " + expected + ", got "
                + arrow.getDeltaMovement().z));
        }
        arrow.discard();
    }
}
