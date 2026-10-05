package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;

import aetherial.enchant.AeClearstrikeTargeting;

@Mixin(LocalPlayer.class)
public class LocalPlayerClearstrikeMixin {
    @Inject(method = "raycastHitResult", at = @At("RETURN"), cancellable = true)
    private void aetherial$pickThroughClearstrikeFoliage(float partialTicks, Entity camera,
                                                          CallbackInfoReturnable<HitResult> cir) {
        cir.setReturnValue(AeClearstrikeTargeting.pick((LocalPlayer) (Object) this, camera, partialTicks,
            cir.getReturnValue()));
    }
}
