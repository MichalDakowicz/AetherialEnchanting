package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.PowderSnowBlock;

import aetherial.enchant.AeEnchantments;

@Mixin(PowderSnowBlock.class)
public abstract class PowderSnowPowderstepMixin {
    // Vanilla's collision method owns the fall-distance, standing-above, and crouch-descent rules.
    // Widen only its leather-boot eligibility gate so those rules remain the same for Powderstep.
    @Inject(method = "canEntityWalkOnPowderSnow", at = @At("HEAD"), cancellable = true)
    private static void aetherial$powderstepWalksOnSnow(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (!(entity instanceof LivingEntity wearer)) {
            return;
        }

        var enchantment = wearer.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.POWDERSTEP);
        if (enchantment.isPresent()
            && wearer.getItemBySlot(EquipmentSlot.FEET).getEnchantmentLevel(enchantment.get()) > 0) {
            result.setReturnValue(true);
        }
    }
}
