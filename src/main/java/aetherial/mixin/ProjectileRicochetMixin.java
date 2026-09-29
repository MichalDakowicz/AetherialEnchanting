package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;

import aetherial.enchant.AeRicochet;

@Mixin(Projectile.class)
public class ProjectileRicochetMixin {
    @Inject(method = "applyOnProjectileSpawned", at = @At("TAIL"))
    private void aetherial$markRicochet(ServerLevel level, ItemStack ammo, CallbackInfo callback) {
        if ((Object)this instanceof AbstractArrow arrow) {
            AeRicochet.launched(level, arrow);
        }
    }
}
