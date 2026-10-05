package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ghast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ghast chargeTime counts upward, including from negative post-shot cooldown. */
@Mixin(targets = "net.minecraft.world.entity.monster.Ghast$GhastShootFireballGoal")
public abstract class GhastAttackStaggerMixin {
    @Shadow @Final private Ghast ghast;
    @Shadow public int chargeTime;

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$staggerGhastCharge(CallbackInfo callback) {
        LivingEntity target = this.ghast.getTarget();
        if (target != null && target.distanceToSqr(this.ghast) < 4096.0
                && this.ghast.hasLineOfSight(target) && AeStagger.holdAttackTick(this.ghast)) {
            this.chargeTime--;
        }
    }
}
