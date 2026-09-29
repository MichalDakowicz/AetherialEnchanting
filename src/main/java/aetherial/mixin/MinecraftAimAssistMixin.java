package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import aetherial.client.AimAssistHighlights;

@Mixin(Minecraft.class)
public class MinecraftAimAssistMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void aetherial$highlightAimAssist(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (AimAssistHighlights.highlights(entity)) {
            result.setReturnValue(true);
        }
    }
}
