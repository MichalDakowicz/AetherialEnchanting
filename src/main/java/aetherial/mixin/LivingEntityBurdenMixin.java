package aetherial.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import aetherial.enchant.AeBurden;

@Mixin(LivingEntity.class)
public abstract class LivingEntityBurdenMixin {
    @Shadow protected abstract double getEffectiveGravity();
    @Shadow protected abstract float getAirDrag();

    // Apply after vanilla includes block factors and Jump Boost. Modifying only jump_strength would leave
    // the potion's additive power outside the penalty and would confuse height with launch velocity.
    @ModifyReturnValue(method = "getJumpPower(F)F", at = @At("RETURN"))
    private float aetherial$lowerBurdenJump(float ordinary) {
        return AeBurden.jumpPower((LivingEntity) (Object) this, ordinary, this.getEffectiveGravity(), this.getAirDrag());
    }
}
