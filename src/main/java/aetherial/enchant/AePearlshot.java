package aetherial.enchant;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Conditions and launch shared by bows and crossbows. */
public final class AePearlshot {
    private AePearlshot() {}

    public static boolean active(Player player, ItemStack weapon) {
        return player.isShiftKeyDown() && player.getOffhandItem().is(Items.ENDER_PEARL)
            && player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .get(AeEnchantments.PEARLSHOT).map(weapon.getEnchantments()::getLevel).orElse(0) > 0;
    }

    public static boolean hasArrow(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(ItemTags.ARROWS)) {
                return true;
            }
        }
        return false;
    }

    public static ThrownEnderpearl create(ServerLevel level, Player player) {
        ItemStack offhand = player.getOffhandItem();
        ItemStack pearl = offhand.copyWithCount(1);
        if (!player.hasInfiniteMaterials()) {
            offhand.shrink(1);
        }
        return new ThrownEnderpearl(level, player, pearl);
    }

    public static void shootCrossbow(ServerLevel level, Player player, ItemStack weapon,
                                     float power, float uncertainty) {
        if (!active(player, weapon)) {
            return;
        }
        ThrownEnderpearl pearl = create(level, player);
        Projectile.spawnProjectile(pearl, level, new ItemStack(Items.ENDER_PEARL),
            projectile -> projectile.shoot(player.getViewVector(1.0F).x,
                player.getViewVector(1.0F).y, player.getViewVector(1.0F).z, power, uncertainty));
    }
}
