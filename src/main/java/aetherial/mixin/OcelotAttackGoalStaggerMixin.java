package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.OcelotAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cats and similar pouncing mobs use OcelotAttackGoal instead of MeleeAttackGoal. */
@Mixin(OcelotAttackGoal.class)
public abstract class OcelotAttackGoalStaggerMixin {
    @Shadow @Final private Mob mob;
    @Shadow private int attackTime;

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$staggerPounceTimer(CallbackInfo callback) {
        if (AeStagger.holdAttackTick(this.mob)) {
            this.attackTime = this.attackTime <= 0 ? 2 : this.attackTime + 1;
        }
    }
}
