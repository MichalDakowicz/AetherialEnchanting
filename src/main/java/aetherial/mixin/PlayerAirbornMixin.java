package aetherial.mixin;

import aetherial.enchant.AeAirborn;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerAirbornMixin {
    // Replace the airborne gate before NeoForge's BreakSpeed event, rather than multiplying its final
    // result: a cancelled or overridden break speed must stay in control, and water's penalty must survive.
    @ModifyExpressionValue(method = "getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;"
        + "Lnet/minecraft/core/BlockPos;)F", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;onGround()Z"))
    private boolean aetherial$airbornMining(boolean grounded) {
        return grounded || AeAirborn.level((Player) (Object) this) > 0;
    }

    @Inject(method = "travel(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"))
    private void aetherial$hover(Vec3 input, CallbackInfo callback) {
        AeAirborn.beforeTravel((Player) (Object) this);
    }

    // The old landing reset ran only at travel's head. Rocketeer can clear onGround before the next travel,
    // so a real landing was missed. Observe the collision result while starting the timed recharge instead.
    @Inject(method = "travel(Lnet/minecraft/world/phys/Vec3;)V", at = @At("RETURN"))
    private void aetherial$hoverEnd(Vec3 input, CallbackInfo callback) {
        AeAirborn.afterTravel((Player) (Object) this);
    }

    @ModifyReturnValue(method = "getFlyingSpeed()F", at = @At("RETURN"))
    private float aetherial$hoverSteering(float speed) {
        return AeAirborn.hovering((Player) (Object) this) ? speed * 0.3F : speed;
    }
}
