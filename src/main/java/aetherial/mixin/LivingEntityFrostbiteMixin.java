package aetherial.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import aetherial.enchant.AeFrostbite;

@Mixin(LivingEntity.class)
public abstract class LivingEntityFrostbiteMixin {
    // Zero movement speed does not prevent Jump Boost's additive launch. The frozen attribute is synced to
    // clients, so checking it here also prevents a local player's jump before the server correction arrives.
    @ModifyReturnValue(method = "getJumpPower(F)F", at = @At("RETURN"))
    private float aetherial$freezeJump(float ordinary) {
        return AeFrostbite.isFrozen((LivingEntity) (Object) this) ? 0.0F : ordinary;
    }
}
