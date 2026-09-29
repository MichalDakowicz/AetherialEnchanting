package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;

import aetherial.enchant.AeRecall;

@Mixin(Projectile.class)
public class ProjectileRecallMixin {
    @Inject(method = "applyOnProjectileSpawned", at = @At("TAIL"))
    private void aetherial$markRecall(ServerLevel level, ItemStack ammo, CallbackInfo callback) {
        if ((Object)this instanceof AbstractArrow arrow) {
            AeRecall.launched(level, arrow);
        }
    }
}
