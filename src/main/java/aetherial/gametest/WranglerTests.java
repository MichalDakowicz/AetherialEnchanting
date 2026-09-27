package aetherial.gametest;

import java.lang.reflect.Field;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;

public final class WranglerTests {
    private WranglerTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "wrangler_reel_pulls_living_targets_only", WranglerTests::reel);
    }

    private static void reel(GameTestHelper helper) {
        Holder<Enchantment> wrangler = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(AeEnchantments.WRANGLER);
        if (wrangler.value().getMaxLevel() != 3
            || !new ItemStack(Items.FISHING_ROD).supportsEnchantment(wrangler)
            || !wrangler.value().matchingSlot(EquipmentSlot.MAINHAND)) {
            helper.fail(Component.literal("Wrangler definition is not three-level fishing rod enchantment"));
        }

        Player angler = helper.makeMockServerPlayer(GameType.SURVIVAL);
        BlockPos anglerPos = helper.absolutePos(new BlockPos(0, 2, 0));
        angler.setPos(anglerPos.getX() + 0.5, anglerPos.getY(), anglerPos.getZ() + 0.5);
        IronGolem mob = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(0, 2, 2));
        double vanilla = pull(helper, angler, mob, wrangler, 0, false);
        for (int level = 1; level <= 3; level++) {
            double actual = pull(helper, angler, mob, wrangler, level, level == 3);
            assertMultiplier(helper, "mob at level " + level, actual, vanilla, level + 1);
        }

        Player targetPlayer = helper.makeMockServerPlayer(GameType.SURVIVAL);
        targetPlayer.setPos(mob.getX(), mob.getY(), mob.getZ());
        double playerPull = pull(helper, angler, targetPlayer, wrangler, 3, false);
        assertMultiplier(helper, "player", playerPull, vanilla, 4);

        ItemEntity item = new ItemEntity(helper.getLevel(), mob.getX(), mob.getY(), mob.getZ(),
            new ItemStack(Items.STONE));
        double itemPull = pull(helper, angler, item, wrangler, 3, false);
        assertMultiplier(helper, "item", itemPull, vanilla, 1);
        mob.discard();
        helper.succeed();
    }

    private static double pull(GameTestHelper helper, Player angler, Entity target,
                               Holder<Enchantment> wrangler, int level, boolean swapRod) {
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        if (level > 0) {
            rod.enchant(wrangler, level);
        }
        angler.setItemInHand(InteractionHand.MAIN_HAND, rod);
        ((FishingRodItem) rod.getItem()).use(helper.getLevel(), angler, InteractionHand.MAIN_HAND);
        FishingHook hook = angler.fishing;
        if (hook == null) {
            helper.fail(Component.literal("Wrangler cast did not spawn hook"));
        }
        hook.setPos(target.getX(), target.getY(), target.getZ());
        setHookedEntity(helper, hook, target);
        target.setDeltaMovement(Vec3.ZERO);
        if (swapRod) {
            angler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD));
        }
        hook.retrieve(angler.getMainHandItem());
        return target.getDeltaMovement().length();
    }

    private static void setHookedEntity(GameTestHelper helper, FishingHook hook, Entity target) {
        try {
            Field field = FishingHook.class.getDeclaredField("hookedIn");
            field.setAccessible(true);
            field.set(hook, target);
        } catch (ReflectiveOperationException error) {
            helper.fail(Component.literal("Could not hook target: " + error));
        }
    }

    private static void assertMultiplier(GameTestHelper helper, String target, double actual,
                                         double vanilla, double expected) {
        double ratio = actual / vanilla;
        if (vanilla <= 0.0 || Math.abs(ratio - expected) > 0.01) {
            helper.fail(Component.literal("Wrangler " + target + " pull ratio was " + ratio
                + ", expected " + expected));
        }
    }
}
