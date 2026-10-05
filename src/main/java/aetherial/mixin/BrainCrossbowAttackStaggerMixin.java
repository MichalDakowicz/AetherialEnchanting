package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.CrossbowAttack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Piglin-style brain crossbows do not use RangedCrossbowAttackGoal. */
@Mixin(CrossbowAttack.class)
public abstract class BrainCrossbowAttackStaggerMixin {
    @Shadow private int attackDelay;

    @Inject(method = "crossbowAttack", at = @At("HEAD"))
    private void aetherial$staggerBrainCrossbowDelay(Mob body, LivingEntity target, CallbackInfo callback) {
        if (this.attackDelay > 0 && AeStagger.holdAttackTick(body)) {
            this.attackDelay++;
        }
    }

    @Inject(method = "crossbowAttack", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/monster/RangedAttackMob;performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"),
        cancellable = true)
    private void aetherial$holdBrainCrossbowShot(Mob body, LivingEntity target, CallbackInfo callback) {
        if (AeStagger.holdAttackTick(body)) {
            callback.cancel();
        }
    }
}
