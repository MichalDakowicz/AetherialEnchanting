package aetherial.mixin;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import aetherial.client.VisionClientEffects;

/** Applies Vision after vanilla has resolved potion lighting, so the enchantment remains a rendering rule only. */
@Mixin(LightmapRenderStateExtractor.class)
public class LightmapRenderStateExtractorMixin {
    @Inject(
        method = "extract(Lnet/minecraft/client/renderer/state/LightmapRenderState;F)V",
        at = @At("TAIL"))
    private void aetherial$applyVision(LightmapRenderState state, float partialTicks, CallbackInfo callbackInfo) {
        VisionClientEffects.applyLightmap(state);
    }
}
