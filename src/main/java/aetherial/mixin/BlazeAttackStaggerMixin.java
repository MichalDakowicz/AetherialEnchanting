package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.monster.Blaze;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blaze has one private timer shared by its melee swipe and fireball burst. */
@Mixin(targets = "net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal")
public abstract class BlazeAttackStaggerMixin {
    @Shadow @Final private Blaze blaze;
    @Shadow private int attackTime;

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$staggerBlazeTimer(CallbackInfo callback) {
        if (AeStagger.holdAttackTick(this.blaze)) {
            this.attackTime = this.attackTime <= 0 ? 2 : this.attackTime + 1;
        }
    }
}
