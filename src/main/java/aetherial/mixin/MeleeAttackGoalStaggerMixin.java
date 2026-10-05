package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pauses the attack timer without pausing pursuit, pathfinding or look control. */
@Mixin(MeleeAttackGoal.class)
public abstract class MeleeAttackGoalStaggerMixin {
    @Shadow @Final protected PathfinderMob mob;
    @Shadow private int ticksUntilNextAttack;

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$staggerMeleeTimer(CallbackInfo callback) {
        if (AeStagger.holdAttackTick(this.mob)) {
            // Vanilla decrements once in tick. Starting from zero requires two extra ticks: one would
            // immediately decrement back to zero and still permit an attack this frame.
            this.ticksUntilNextAttack += this.ticksUntilNextAttack == 0 ? 2 : 1;
        }
    }
}
