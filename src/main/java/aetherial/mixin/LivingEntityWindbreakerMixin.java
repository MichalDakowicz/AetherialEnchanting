package aetherial.mixin;

import aetherial.enchant.AeWindbreaker;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityWindbreakerMixin {
    // Vanilla has no hard flight cap. Evaluate its velocity map in scaled units: s * F(v / s). This
    // preserves drag, steering and dive/lift exchange while raising terminal speeds by exactly s.
    // Multiplying F(v) alone would compound the bonus each tick and eventually produce runaway flight.
    @ModifyVariable(method = "updateFallFlyingMovement", at = @At("HEAD"), argsOnly = true)
    private Vec3 aetherial$scaledFlightInput(Vec3 movement) {
        return movement.scale(1 / AeWindbreaker.multiplier((LivingEntity) (Object) this));
    }

    @ModifyReturnValue(method = "updateFallFlyingMovement", at = @At("RETURN"))
    private Vec3 aetherial$scaledFlightOutput(Vec3 movement) {
        return movement.scale(AeWindbreaker.multiplier((LivingEntity) (Object) this));
    }
}
