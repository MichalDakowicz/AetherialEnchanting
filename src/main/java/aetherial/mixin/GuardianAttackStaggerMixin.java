package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Guardian;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Guardian beam buildup counts upward; hold progress without suppressing aim or damage. */
@Mixin(targets = "net.minecraft.world.entity.monster.Guardian$GuardianAttackGoal")
public abstract class GuardianAttackStaggerMixin {
    @Shadow @Final private Guardian guardian;
    @Shadow private int attackTime;

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$staggerGuardianBeam(CallbackInfo callback) {
        LivingEntity target = this.guardian.getTarget();
        if (target != null && this.guardian.hasLineOfSight(target)
                && AeStagger.holdAttackTick(this.guardian)) {
            this.attackTime--;
        }
    }
}
