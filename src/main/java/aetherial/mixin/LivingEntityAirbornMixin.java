package aetherial.mixin;

import aetherial.enchant.AeAirborn;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class LivingEntityAirbornMixin {
    // Slow Falling resets fall distance and would forgive the drop. Suppressing gravity while braking
    // instead preserves accumulated fall distance on landing and allows the ordinary fall to resume at expiry.
    @ModifyReturnValue(method = "getEffectiveGravity()D", at = @At("RETURN"))
    private double aetherial$hoverGravity(double gravity) {
        return (Object) this instanceof Player player && AeAirborn.hovering(player) ? 0 : gravity;
    }
}
