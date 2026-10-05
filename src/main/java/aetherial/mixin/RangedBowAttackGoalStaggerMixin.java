package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Slows the interval and holds an already drawn bow until an allowed attack tick. */
@Mixin(RangedBowAttackGoal.class)
public abstract class RangedBowAttackGoalStaggerMixin {
    @Shadow @Final private Mob mob;
    @Shadow private int attackTime;

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$staggerBowTimer(CallbackInfo callback) {
        if (!this.mob.isUsingItem() && this.attackTime >= 0 && AeStagger.holdAttackTick(this.mob)) {
            this.attackTime += this.attackTime == 0 ? 2 : 1;
        }
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/Mob;stopUsingItem()V", ordinal = 1), cancellable = true)
    private void aetherial$holdDrawnShot(CallbackInfo callback) {
        if (AeStagger.holdAttackTick(this.mob)) {
            // This is the release branch's stopUsingItem, after navigation and aim. Cancelling here keeps
            // the draw charged; cancelling only the launch would consume it without firing.
            callback.cancel();
        }
    }
}
