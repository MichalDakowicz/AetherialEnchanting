package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Slime and magma cube attack on contact, independent of their movement goal. */
@Mixin(AbstractCubeMob.class)
public abstract class CubeMobAttackStaggerMixin {
    @Inject(method = "dealDamage", at = @At("HEAD"), cancellable = true)
    private void aetherial$holdCubeContactAttack(LivingEntity target, CallbackInfo callback) {
        if (AeStagger.holdAttackTick((AbstractCubeMob) (Object) this)) {
            callback.cancel();
        }
    }
}
