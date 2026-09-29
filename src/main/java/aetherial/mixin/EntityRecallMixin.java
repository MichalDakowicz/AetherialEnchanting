package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

import aetherial.enchant.AeRecall;

@Mixin(Entity.class)
public class EntityRecallMixin {
    @Inject(method = "remove", at = @At("HEAD"))
    private void aetherial$returnOnDespawn(Entity.RemovalReason reason, CallbackInfo callback) {
        if (reason == Entity.RemovalReason.DISCARDED && (Object)this instanceof AbstractArrow arrow) {
            AeRecall.discarded(arrow);
        }
    }
}
