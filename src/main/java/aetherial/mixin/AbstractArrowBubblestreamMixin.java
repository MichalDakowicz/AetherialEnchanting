package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

import aetherial.registry.AeAttachments;

/** Vanilla already emits underwater bubble particles; only its 0.6 water drag needs replacing. */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowBubblestreamMixin {
    @Inject(method = "getWaterInertia", at = @At("HEAD"), cancellable = true)
    private void aetherial$useAirDragInWater(CallbackInfoReturnable<Float> callback) {
        AbstractArrow arrow = (AbstractArrow)(Object)this;
        if (arrow.getData(AeAttachments.BUBBLESTREAM_ARROW.get())) {
            callback.setReturnValue(0.99F);
        }
    }
}
