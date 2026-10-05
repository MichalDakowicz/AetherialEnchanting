package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shulker bullets use a private attackTime, separate from RangedAttackGoal. */
@Mixin(targets = "net.minecraft.world.entity.monster.Shulker$ShulkerAttackGoal")
public abstract class ShulkerAttackStaggerMixin {
    @Shadow @Final private Shulker this$0;
    @Shadow private int attackTime;

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$staggerShulkerTimer(CallbackInfo callback) {
        if (AeStagger.holdAttackTick(this.this$0)) {
            this.attackTime = this.attackTime <= 0 ? 2 : this.attackTime + 1;
        }
    }
}
