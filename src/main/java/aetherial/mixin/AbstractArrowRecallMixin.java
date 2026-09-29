package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

import aetherial.enchant.AeRecall;
import aetherial.enchant.AeRicochet;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowRecallMixin {
    @Shadow
    protected abstract boolean isInGround();

    @Unique
    private double aetherial$impactSpeed;

    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void aetherial$rememberMobImpact(EntityHitResult hit, CallbackInfo callback) {
        this.aetherial$impactSpeed = ((AbstractArrow)(Object)this).getDeltaMovement().length();
    }

    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void aetherial$recordHit(EntityHitResult hit, CallbackInfo callback) {
        AeRecall.hitEntity((AbstractArrow)(Object)this, hit.getEntity());
    }

    @Inject(method = "onHitEntity", at = @At("TAIL"))
    private void aetherial$bounceFromMob(EntityHitResult hit, CallbackInfo callback) {
        AeRicochet.hitLiving((AbstractArrow)(Object)this, hit.getEntity(), hit.getLocation(),
            this.aetherial$impactSpeed);
    }

    @Inject(method = "onHitBlock", at = @At("HEAD"))
    private void aetherial$rememberBlockImpact(BlockHitResult hit, CallbackInfo callback) {
        this.aetherial$impactSpeed = ((AbstractArrow)(Object)this).getDeltaMovement().length();
    }

    @Inject(method = "onHitBlock", at = @At("TAIL"))
    private void aetherial$returnFromBlock(BlockHitResult hit, CallbackInfo callback) {
        AbstractArrow arrow = (AbstractArrow)(Object)this;
        if (!AeRicochet.hitBlock(arrow, hit, this.aetherial$impactSpeed)) {
            AeRecall.hitBlock(arrow, this.isInGround());
        }
    }

}
