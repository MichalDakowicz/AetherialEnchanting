package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import aetherial.enchant.AeRisen;

@Mixin(LivingEntity.class)
public abstract class LivingEntityRisenMixin {
    @Shadow protected boolean dead;
    @Unique private boolean aetherial$risenChecked;

    @Inject(method = "die", at = @At("RETURN"))
    private void aetherial$returnAfterActualDeath(DamageSource source, CallbackInfo callback) {
        // LivingDeathEvent is cancellable, even by a listener registered after ours. Wait for die() to
        // finish and confirm its death flag, so a saved mob cannot spawn a second live body.
        if (this.dead && !this.aetherial$risenChecked) {
            this.aetherial$risenChecked = true;
            AeRisen.died((LivingEntity) (Object) this, source);
        }
    }
}
