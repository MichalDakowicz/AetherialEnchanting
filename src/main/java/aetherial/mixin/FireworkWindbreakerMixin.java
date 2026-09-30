package aetherial.mixin;

import aetherial.enchant.AeWindbreaker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkWindbreakerMixin {
    @Shadow private LivingEntity attachedToEntity;

    // Both thrust terms must use the same units as glide physics. Scaling only the 1.5 target leaves
    // the 0.1 constant behind and gives a smaller bonus than the promised 20/40/60 percent.
    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 1.5))
    private double aetherial$rocketTarget(double target) {
        return target * AeWindbreaker.multiplier(this.attachedToEntity);
    }

    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 0.1))
    private double aetherial$rocketAcceleration(double acceleration) {
        return acceleration * AeWindbreaker.multiplier(this.attachedToEntity);
    }
}
