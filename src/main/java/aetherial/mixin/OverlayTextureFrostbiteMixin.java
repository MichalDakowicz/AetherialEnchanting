package aetherial.mixin;

import aetherial.enchant.FrostbiteColors;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OverlayTexture.class)
public class OverlayTextureFrostbiteMixin {
    @Shadow @Final private DynamicTexture texture;

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/texture/DynamicTexture;<init>(Ljava/lang/String;IIZ)V"), index = 2)
    private int aetherial$extendFrostPalette(int height) {
        // The native vertex shader fetches integer overlay UVs. Extra rows leave every vanilla hurt/flash
        // texel intact instead of repurposing a row which another renderer can legitimately reference.
        return Math.max(height, FrostbiteColors.ATLAS_HEIGHT);
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"))
    private void aetherial$fillFrostPalette(CallbackInfo callback) {
        NativeImage pixels = this.texture.getPixels();
        for (int row = FrostbiteColors.FIRST_ROW; row < FrostbiteColors.ATLAS_HEIGHT; row++) {
            for (int step = 0; step < 16; step++) {
                pixels.setPixel(step, row, FrostbiteColors.pixel(step, row));
            }
        }
    }
}
