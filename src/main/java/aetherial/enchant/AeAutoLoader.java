package aetherial.enchant;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import aetherial.mixin.ProjectileWeaponDrawInvoker;
import aetherial.registry.AeDataComponents;

/** Passive crossbow charge, bounded to one extra shot at I and two at II. */
public final class AeAutoLoader {
    private AeAutoLoader() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeAutoLoader::onPlayerTick);
    }

    public static int level(Level world, ItemStack weapon) {
        if (!(weapon.getItem() instanceof CrossbowItem)) {
            return 0;
        }
        return world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.AUTOLOADER).map(weapon.getEnchantments()::getLevel).orElse(0);
    }

    public static void afterShot(Level world, Player shooter, ItemStack weapon) {
        if (world.isClientSide() || weapon.isEmpty() || CrossbowItem.isCharged(weapon)) {
            return;
        }
        int level = level(world, weapon);
        if (level == 0) {
            return;
        }
        int ticks = AutoLoaderState.duration(CrossbowItem.getChargeDuration(weapon, shooter), level);
        AutoLoaderState next = AutoLoaderState.afterShot(
            weapon.get(AeDataComponents.AUTOLOADER_STATE.get()), level, ticks);
        if (next == null) {
            weapon.remove(AeDataComponents.AUTOLOADER_STATE.get());
        } else {
            weapon.set(AeDataComponents.AUTOLOADER_STATE.get(), next);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel)) {
            return;
        }
        advance(event.getEntity());
    }

    /** One server tick of passive charging; shared with headless tests that have no networked player. */
    public static void advance(Player player) {
        // The inventory contains the selected stack too. One pass avoids charging it twice in a tick.
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack weapon = player.getInventory().getItem(slot);
            AutoLoaderState state = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
            if (state == null) {
                continue;
            }
            int level = level(player.level(), weapon);
            if (level == 0) {
                weapon.remove(AeDataComponents.AUTOLOADER_STATE.get());
                continue;
            }
            if (CrossbowItem.isCharged(weapon)) {
                // This used to clear the state from any charged crossbow, which included the tick straight after
                // the chain's own automatic load: the stage was gone before the player fired, afterShot saw a
                // fresh shot and queued stage one again, and every automatic shot queued another for ever at both
                // levels. The gametests fired on the tick of the load and so never gave this line a tick to run.
                //
                // Only a load with time still on the countdown is cleared now. Vanilla's manual load is already
                // cleared by the tryLoadProjectiles hook; this catches the rest. It cannot tell a load that lands
                // while the countdown sits at zero waiting for arrows, which would take this chain's extra shot;
                // a flag in the state would, and only a command or another mod can charge a crossbow that way.
                if (!state.survivesCharge()) {
                    weapon.remove(AeDataComponents.AUTOLOADER_STATE.get());
                }
                continue;
            }
            boolean held = weapon == player.getMainHandItem() || weapon == player.getOffhandItem();
            if (level == 1 && !held) {
                continue;
            }
            AutoLoaderState next = state.tick();
            if (next.ticksRemaining() > 0 || !loadArrow(player, weapon)) {
                weapon.set(AeDataComponents.AUTOLOADER_STATE.get(), next);
            } else {
                weapon.set(AeDataComponents.AUTOLOADER_STATE.get(), new AutoLoaderState(0, next.stage()));
            }
        }
    }

    private static boolean loadArrow(Player player, ItemStack weapon) {
        // CrossbowItem.tryLoadProjectiles selects fireworks from the offhand first. Autoloader specifically
        // promises arrows, so select an arrow and let vanilla draw handle its ammo cost and Multishot count.
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack ammo = player.getInventory().getItem(slot);
            if (!ammo.is(ItemTags.ARROWS)) {
                continue;
            }
            List<ItemStack> drawn = ProjectileWeaponDrawInvoker.aetherial$draw(weapon, ammo, player);
            if (!drawn.isEmpty()) {
                weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.ofNonEmpty(drawn));
                return true;
            }
        }
        return false;
    }
}
