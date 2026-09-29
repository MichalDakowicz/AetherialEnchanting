package aetherial.enchant;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;

import aetherial.registry.AeAttachments;

/** Returns one consumed arrow after its first missed impact or despawn roll. */
public final class AeRecall {
    private AeRecall() {}

    public static void launched(ServerLevel level, AbstractArrow arrow) {
        if (!(arrow.getOwner() instanceof Player)
                || arrow.pickup != AbstractArrow.Pickup.ALLOWED) {
            return;
        }
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon == null) {
            return;
        }
        int enchantmentLevel = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.RECALL).map(weapon.getEnchantments()::getLevel).orElse(0);
        if (enchantmentLevel > 0) {
            arrow.setData(AeAttachments.RECALL_STATE.get(), new RecallState(enchantmentLevel, false, false));
        }
    }

    public static void hitEntity(AbstractArrow arrow, net.minecraft.world.entity.Entity entity) {
        if (!(entity instanceof LivingEntity) || arrow.level().isClientSide()) {
            return;
        }
        RecallState state = arrow.getExistingDataOrNull(AeAttachments.RECALL_STATE.get());
        if (state != null && !state.hitLiving()) {
            arrow.setData(AeAttachments.RECALL_STATE.get(), state.withHitLiving());
        }
    }

    public static void hitBlock(AbstractArrow arrow, boolean inGround) {
        if (!arrow.level().isClientSide() && inGround) {
            roll(arrow);
        }
    }

    public static void discarded(AbstractArrow arrow) {
        if (!arrow.level().isClientSide()) {
            roll(arrow);
        }
    }

    private static void roll(AbstractArrow arrow) {
        RecallState state = arrow.getExistingDataOrNull(AeAttachments.RECALL_STATE.get());
        if (state == null || state.hitLiving() || state.attempted()) {
            return;
        }
        arrow.setData(AeAttachments.RECALL_STATE.get(), state.withAttempted());
        if (arrow.getRandom().nextFloat() >= state.level() * 0.25F
                || !(arrow.getOwner() instanceof Player shooter)
                || arrow.pickup != AbstractArrow.Pickup.ALLOWED) {
            return;
        }
        ItemStack returned = arrow.getPickupItemStackOrigin().copyWithCount(1);
        shooter.getInventory().add(returned);
        if (!returned.isEmpty() && arrow.level() instanceof ServerLevel level) {
            shooter.spawnAtLocation(level, returned);
        }
        arrow.discard();
    }
}
