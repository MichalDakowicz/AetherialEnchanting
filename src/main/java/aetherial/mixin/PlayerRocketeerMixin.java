package aetherial.mixin;

import aetherial.enchant.AeRocketeer;
import aetherial.enchant.AeAirborn;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerRocketeerMixin {
    @Inject(method = "travel(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"))
    private void aetherial$finishTakeoff(Vec3 input, CallbackInfo callback) {
        AeRocketeer.beforeTravel((Player) (Object) this);
    }

    @Inject(method = "travel(Lnet/minecraft/world/phys/Vec3;)V", at = @At("RETURN"))
    private void aetherial$finishHoverLift(Vec3 input, CallbackInfo callback) {
        AeRocketeer.afterTravel((Player) (Object) this);
    }

    // Vanilla starts gliding on a fresh airborne jump before it sends changed input. Hover stops gliding
    // again later that tick, leaving an attached rocket with no thrust. Predict the vertical pulse instead.
    @Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
    private void aetherial$keepHoverDuringLift(CallbackInfoReturnable<Boolean> callback) {
        Player player = (Player) (Object) this;
        if (AeAirborn.hovering(player)) {
            AeRocketeer.predictHoverLift(player);
            callback.setReturnValue(false);
        } else if (AeRocketeer.takingOff(player) || AeRocketeer.predictTakeoff(player)) {
            // Client vanilla would start gliding and send its glide command before the changed jump input.
            // Keep both sides in the second-jump ascent until its apex instead of shortening the launch.
            callback.setReturnValue(false);
        }
    }
}
