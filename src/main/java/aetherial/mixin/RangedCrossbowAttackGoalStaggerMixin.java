package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Preserves the charged crossbow while extending its countdown and release tick. */
@Mixin(RangedCrossbowAttackGoal.class)
public abstract class RangedCrossbowAttackGoalStaggerMixin {
    @Shadow @Final private Mob mob;
    @Shadow private int attackDelay;

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$staggerCrossbowDelay(CallbackInfo callback) {
        if (this.attackDelay > 0 && AeStagger.holdAttackTick(this.mob)) {
            this.attackDelay++;
        }
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/monster/RangedAttackMob;performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"),
        cancellable = true)
    private void aetherial$holdChargedShot(CallbackInfo callback) {
        if (AeStagger.holdAttackTick(this.mob)) {
            // Vanilla resets to UNCHARGED after this call. Cancelling just before it keeps the loaded bolt.
            callback.cancel();
        }
    }
}
