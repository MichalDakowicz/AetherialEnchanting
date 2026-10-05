package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Covers the generic RangedAttackMob goal used by snow golems and similar mobs. */
@Mixin(RangedAttackGoal.class)
public abstract class RangedAttackGoalStaggerMixin {
    @Shadow @Final private Mob mob;
    @Shadow private int attackTime;

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$staggerRangedTimer(CallbackInfo callback) {
        if (this.attackTime >= 0 && AeStagger.holdAttackTick(this.mob)) {
            this.attackTime += this.attackTime == 0 ? 2 : 1;
        }
    }
}
