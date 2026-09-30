package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;

import aetherial.enchant.AeEnchantments;
import aetherial.registry.AeAttachments;

/** Records firing weapon on the arrow because clients do not receive vanilla's firedFromWeapon field. */
@Mixin(Projectile.class)
public class ProjectileBubblestreamMixin {
    @Inject(method = "applyOnProjectileSpawned", at = @At("TAIL"))
    private void aetherial$markBubblestream(ServerLevel level, ItemStack ammo, CallbackInfo callback) {
        Projectile projectile = (Projectile)(Object)this;
        if (!(projectile instanceof AbstractArrow arrow)) {
            return;
        }
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon != null && weapon.is(AeEnchantments.BUBBLESTREAM_ENCHANTABLE)
                && level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .get(AeEnchantments.BUBBLESTREAM).map(weapon.getEnchantments()::getLevel).orElse(0) > 0) {
            arrow.setData(AeAttachments.BUBBLESTREAM_ARROW.get(), true);
        }
    }
}
