package aetherial.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import aetherial.enchant.AePullbackArrow;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowPullbackMixin implements AePullbackArrow {
    private static final String AETHERIAL_DAMAGE_SCALE = "aetherial_pullback_damage_scale";

    @Unique
    private float aetherial$damageVelocityScale = 1.0F;

    @Override
    public void aetherial$setDamageVelocityScale(float scale) {
        this.aetherial$damageVelocityScale = scale;
    }

    @Override
    public float aetherial$getDamageVelocityScale() {
        return this.aetherial$damageVelocityScale;
    }

    // Arrow speed feeds damage after weapon enchantments such as Power have modified the damage value.
    // Scaling that speed here keeps those enchantments within Pullback's old damage curve while leaving
    // actual movement, range, knockback direction, and projectile effects at the new speed.
    @ModifyExpressionValue(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/Vec3;length()D"))
    private double aetherial$capPullbackHitSpeed(double speed) {
        return speed * this.aetherial$damageVelocityScale;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void aetherial$savePullbackScale(ValueOutput output, CallbackInfo callback) {
        if (this.aetherial$damageVelocityScale != 1.0F) {
            output.putFloat(AETHERIAL_DAMAGE_SCALE, this.aetherial$damageVelocityScale);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void aetherial$loadPullbackScale(ValueInput input, CallbackInfo callback) {
        this.aetherial$damageVelocityScale = input.getFloatOr(AETHERIAL_DAMAGE_SCALE, 1.0F);
    }
}
