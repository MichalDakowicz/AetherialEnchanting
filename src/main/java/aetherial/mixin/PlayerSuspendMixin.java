package aetherial.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import aetherial.enchant.AeSuspend;

@Mixin(Player.class)
public abstract class PlayerSuspendMixin {
    // Player.travel rather than travelInAir, because the grace has to see every tick. A draw that ends while the
    // player is in water takes travelInFluid, and a hook only on the air path would miss that tick and keep the
    // grace armed, starting it later on leaving the water. Every branch of Player.travel ends in the super call,
    // so this sees each simulated movement tick whichever physics then runs.
    @Inject(method = "travel(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"))
    private void aetherial$suspendBeforeTravel(Vec3 input, CallbackInfo callback) {
        AeSuspend.beforeTravel((Player) (Object) this);
    }

    // RETURN rather than TAIL: TAIL binds only the last return instruction, and a branchy void method is free to
    // compile with more than one.
    @Inject(method = "travel(Lnet/minecraft/world/phys/Vec3;)V", at = @At("RETURN"))
    private void aetherial$suspendAfterTravel(Vec3 input, CallbackInfo callback) {
        AeSuspend.afterTravel((Player) (Object) this);
    }

    // The air half of getFrictionInfluencedSpeed and nothing else reads this, so scaling it touches air
    // acceleration only, never the ground speed or the fluid paths.
    @ModifyReturnValue(method = "getFlyingSpeed()F", at = @At("RETURN"))
    private float aetherial$suspendAirControl(float speed) {
        return speed * AeSuspend.airControl((Player) (Object) this);
    }
}
