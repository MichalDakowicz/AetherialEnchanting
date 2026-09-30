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

    /**
     * Whether a Pearlshot bow has the arrow the user's rule asks for (Cellar {@code 42e7481f}: an arrow must be
     * available, and stays unconsumed).
     *
     * <p>Infinite materials count as one, because that is what every vanilla bow already does: {@code BowItem.use}
     * draws when {@code hasInfiniteMaterials()} whatever the inventory holds, and {@code Player.getProjectile} hands
     * a creative player a fresh arrow. The first build read the rule as "a real arrow item, even in creative", so a
     * creative player with no arrows could not draw the bow at all — and because the refused click then fell
     * through to the offhand, the pearl was thrown by hand instead. Both halves of the user's report ("it doesnt
     * throw the pearl" and the hand throw) fit that, most likely tested in creative. A bow that fires in creative
     * for everyone else but refuses for exactly this enchantment is a surprise, not a rule; the rule is about
     * survival, where ammo is something the player can run out of.
     *
     * <p>Still an inventory scan plus this one branch, not a switch to {@code !getProjectile(bow).isEmpty()},
     * although that would also say yes in creative: {@code getProjectile} ends in NeoForge's
     * {@code LivingGetProjectileEvent}, where another mod may hand over ammo from outside the inventory, and
     * whether such a quiver arrow is "available" to this rule is a question nobody has answered.
     */
    public static boolean hasArrow(Player player) {
        if (player.hasInfiniteMaterials()) {
            return true;
        }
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
