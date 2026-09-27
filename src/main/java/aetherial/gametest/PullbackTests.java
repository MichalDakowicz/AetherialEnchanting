package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;

public final class PullbackTests {
    private PullbackTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "pullback_overdraw_speeds_bow_arrows", PullbackTests::overdraw);
    }

    private static void overdraw(GameTestHelper helper) {
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> pullback = enchantments.getOrThrow(AeEnchantments.PULLBACK);
        if (pullback.value().getMaxLevel() != 3
            || !pullback.value().matchingSlot(EquipmentSlot.MAINHAND)
            || !new ItemStack(Items.BOW).supportsEnchantment(pullback)
            || new ItemStack(Items.CROSSBOW).supportsEnchantment(pullback)
            || !Enchantment.areCompatible(pullback, enchantments.getOrThrow(Enchantments.POWER))
            || !Enchantment.areCompatible(pullback, enchantments.getOrThrow(Enchantments.PUNCH))) {
            helper.fail(Component.literal("Pullback definition is not bow-only, three-level, and Power/Punch compatible"));
        }

        double vanilla = fire(helper, pullback, 0, 40);
        double fullDraw = fire(helper, pullback, 3, 20);
        double halfway = fire(helper, pullback, 3, 30);
        double first = fire(helper, pullback, 1, 40);
        double second = fire(helper, pullback, 2, 40);
        double third = fire(helper, pullback, 3, 40);
        double beyond = fire(helper, pullback, 3, 60);

        assertRatio(helper, "vanilla full draw", fullDraw, vanilla, 1.0);
        assertRatio(helper, "half overdraw", halfway, vanilla, 1.15);
        assertRatio(helper, "Pullback I", first, vanilla, 1.1);
        assertRatio(helper, "Pullback II", second, vanilla, 1.2);
        assertRatio(helper, "Pullback III", third, vanilla, 1.3);
        assertRatio(helper, "past maximum", beyond, vanilla, 1.3);
        helper.succeed();
    }

    private static double fire(GameTestHelper helper, Holder<Enchantment> pullback, int enchantmentLevel,
                               int heldTicks) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 2, 0));
        player.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        if (enchantmentLevel > 0) {
            bow.enchant(pullback, enchantmentLevel);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        player.getInventory().add(new ItemStack(Items.ARROW));

        // releaseUsing runs vanilla's ammo draw and arrow spawn. The mixin must bind to that exact call;
        // checking only the arithmetic would not catch a missed injection or a lost critical flag.
        boolean fired = ((BowItem) bow.getItem()).releaseUsing(bow, helper.getLevel(), player, 72000 - heldTicks);
        if (!fired) {
            helper.fail(Component.literal("bow refused a shot after " + heldTicks + " ticks"));
        }

        List<AbstractArrow> arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class,
            new AABB(origin).inflate(4.0));
        if (arrows.size() != 1 || !arrows.getFirst().isCritArrow()) {
            helper.fail(Component.literal("Pullback shot did not create one critical arrow"));
        }
        AbstractArrow arrow = arrows.getFirst();
        double speed = arrow.getDeltaMovement().length();
        arrow.discard();
        return speed;
    }

    private static void assertRatio(GameTestHelper helper, String shot, double actual, double vanilla,
                                    double expectedRatio) {
        double ratio = actual / vanilla;
        if (Math.abs(ratio - expectedRatio) > 0.04) {
            helper.fail(Component.literal(shot + " speed ratio was " + ratio + ", expected " + expectedRatio));
        }
    }
}
