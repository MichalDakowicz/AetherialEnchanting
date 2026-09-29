package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

import aetherial.enchant.AeRecall;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowRecallMixin {
    @Shadow
    protected abstract boolean isInGround();

    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void aetherial$recordHit(EntityHitResult hit, CallbackInfo callback) {
        AeRecall.hitEntity((AbstractArrow)(Object)this, hit.getEntity());
    }

    @Inject(method = "onHitBlock", at = @At("TAIL"))
    private void aetherial$returnFromBlock(BlockHitResult hit, CallbackInfo callback) {
        AeRecall.hitBlock((AbstractArrow)(Object)this, this.isInGround());
    }

}
