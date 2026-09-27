package aetherial.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;

import aetherial.enchant.WranglerPull;
import aetherial.registry.AeAttachments;

@Mixin(FishingHook.class)
public class FishingHookWranglerMixin {
    // Vanilla uses the same pull for items and living targets. Wrangler is the lasso, not an item magnet;
    // multiplying only living targets also leaves ordinary retrieved drops' flight untouched.
    @WrapOperation(method = "pullEntity", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 aetherial$strongerReel(Vec3 displacement, double vanillaScale, Operation<Vec3> original,
                                        @Local(argsOnly = true) Entity hookedEntity) {
        FishingHook hook = (FishingHook) (Object) this;
        int level = hookedEntity instanceof LivingEntity
            ? hook.getData(AeAttachments.WRANGLER_LEVEL.get()) : 0;
        return original.call(displacement, vanillaScale * WranglerPull.multiplier(level));
    }
}
