package aetherial.mixin;

import aetherial.enchant.AeRocketeer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityRocketeerMixin {
    @Shadow protected abstract float getAirDrag();

    // Input is a fresh client edge or a server-prepared, paid takeoff. Ordinary jumps, held-key auto-jumps
    // and entities without Rocketeer retain vanilla's jump. Burden is applied once to the two-block target.
    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void aetherial$launch(CallbackInfo callback) {
        // Effective gravity reads the still-stationary body as falling and applies Slow Falling's 0.01.
        // The ascent actually uses normal gravity, so that earlier reading produced too small an impulse.
        if ((Object) this instanceof Player player
                && AeRocketeer.launchJump(player, ((LivingEntity) (Object) this).getGravity(), this.getAirDrag())) {
            callback.cancel();
        }
    }
}
