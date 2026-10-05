package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.monster.Vex;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A held Vex contact attack stays in its charge rather than spending it without dealing damage. */
@Mixin(targets = "net.minecraft.world.entity.monster.Vex$VexChargeAttackGoal")
public abstract class VexAttackStaggerMixin {
    @Shadow @Final private Vex this$0;

    @Inject(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/monster/Vex;doHurtTarget(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)Z"),
        cancellable = true)
    private void aetherial$holdVexContactAttack(CallbackInfo callback) {
        if (AeStagger.holdAttackTick(this.this$0)) {
            callback.cancel();
        }
    }
}
