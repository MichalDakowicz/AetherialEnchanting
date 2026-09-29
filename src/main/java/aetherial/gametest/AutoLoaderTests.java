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
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeAutoLoader;
import aetherial.enchant.AutoLoaderState;
import aetherial.registry.AeDataComponents;

/** Fires real crossbows and waits for the registered player tick listener to charge them. */
public final class AutoLoaderTests {
    private AutoLoaderTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "autoloader_i_charges_one_extra_arrow_only_while_held", 110,
            AutoLoaderTests::levelOne);
        AeGameTest.register(event, "autoloader_ii_charges_two_extra_arrows_in_inventory", 130,
            AutoLoaderTests::levelTwo);
    }

    private static void levelOne(GameTestHelper helper) {
        Player player = shooter(helper);
        ItemStack weapon = weapon(helper, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().add(new ItemStack(Items.ARROW, 2));
        fire(helper, player, weapon);
        int duration = AutoLoaderState.duration(CrossbowItem.getChargeDuration(weapon, player), 1);
        AutoLoaderState state = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
        if (state == null || state.stage() != 1 || state.ticksRemaining() != duration) {
            helper.fail(Component.literal("Autoloader I did not queue first passive charge"));
        }

        player.getInventory().setItem(8, weapon);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        advance(player, 5);
        AutoLoaderState paused = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
        if (paused == null || paused.ticksRemaining() != duration) {
            helper.fail(Component.literal("Autoloader I continued outside the hand"));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().setItem(8, ItemStack.EMPTY);
        advance(player, duration);
        if (!CrossbowItem.isCharged(weapon) || player.getInventory().countItem(Items.ARROW) != 1) {
            helper.fail(Component.literal("Autoloader I failed to load one arrow: charged="
                + CrossbowItem.isCharged(weapon) + " ammo=" + player.getInventory().countItem(Items.ARROW)
                + " state=" + weapon.get(AeDataComponents.AUTOLOADER_STATE.get())));
        }
        fire(helper, player, weapon);
        if (weapon.has(AeDataComponents.AUTOLOADER_STATE.get())) {
            helper.fail(Component.literal("Autoloader I queued a third shot"));
        }
        helper.succeed();
    }

    private static void levelTwo(GameTestHelper helper) {
        Player player = shooter(helper);
        ItemStack weapon = weapon(helper, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().add(new ItemStack(Items.ARROW, 2));
        fire(helper, player, weapon);
        int duration = AutoLoaderState.duration(CrossbowItem.getChargeDuration(weapon, player), 2);
        player.getInventory().setItem(8, weapon);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        advance(player, duration);
        if (!CrossbowItem.isCharged(weapon) || player.getInventory().countItem(Items.ARROW) != 1) {
            helper.fail(Component.literal("Autoloader II did not load from inventory: charged="
                + CrossbowItem.isCharged(weapon) + " ammo=" + player.getInventory().countItem(Items.ARROW)
                + " state=" + weapon.get(AeDataComponents.AUTOLOADER_STATE.get())));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().setItem(8, ItemStack.EMPTY);
        fire(helper, player, weapon);
        AutoLoaderState state = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
        if (state == null || state.stage() != 2) {
            helper.fail(Component.literal("Autoloader II did not queue third shot"));
        }
        advance(player, duration);
        if (!CrossbowItem.isCharged(weapon) || player.getInventory().countItem(Items.ARROW) != 0) {
            helper.fail(Component.literal("Autoloader II did not load third arrow"));
        }
        fire(helper, player, weapon);
        if (weapon.has(AeDataComponents.AUTOLOADER_STATE.get())) {
            helper.fail(Component.literal("Autoloader II queued a fourth shot"));
        }
        helper.succeed();
    }

    private static Player shooter(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 2, 0));
        player.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        player.setXRot(0.0F);
        player.setYRot(0.0F);
        return player;
    }

    private static ItemStack weapon(GameTestHelper helper, int level) {
        Holder<Enchantment> enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.AUTOLOADER);
        if (enchantment.value().getMaxLevel() != 2
                || !new ItemStack(Items.CROSSBOW).supportsEnchantment(enchantment)
                || new ItemStack(Items.BOW).supportsEnchantment(enchantment)) {
            helper.fail(Component.literal("Autoloader definition is not crossbow-only with two levels"));
        }
        ItemStack weapon = new ItemStack(Items.CROSSBOW);
        weapon.enchant(enchantment, level);
        weapon.set(DataComponents.CHARGED_PROJECTILES,
            ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
        return weapon;
    }

    private static void fire(GameTestHelper helper, Player player, ItemStack weapon) {
        ((CrossbowItem)weapon.getItem()).performShooting(helper.getLevel(), player,
            InteractionHand.MAIN_HAND, weapon, 3.15F, 1.0F, null);
    }

    private static void advance(Player player, int ticks) {
        for (int i = 0; i < ticks; i++) {
            AeAutoLoader.advance(player);
        }
    }
}
