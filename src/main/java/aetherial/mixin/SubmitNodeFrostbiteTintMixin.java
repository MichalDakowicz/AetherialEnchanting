package aetherial.mixin;

import aetherial.client.FrostbiteTint;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SubmitNodeCollection.class)
public class SubmitNodeFrostbiteTintMixin {
    @ModifyVariable(method = "submitModel", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int aetherial$tintNativeModel(int overlay, Model<?> model, Object state, PoseStack poses,
            RenderType type, int light, int originalOverlay, int color, TextureAtlasSprite sprite,
            int outline, ModelFeatureRenderer.CrumblingOverlay crumbling) {
        // All native model/layer submissions converge here, including special renderers and ordered
        // translucent shells. Native RGB overlay blending reaches green/brown/dark texture pixels, unlike
        // vertex multiplication. Keep the original model, texture, vertex tint and alpha in a single draw.
        return FrostbiteTint.overlay(overlay, state);
    }
}
