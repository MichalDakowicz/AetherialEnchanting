package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import aetherial.enchant.AePhantomMantle;
import aetherial.registry.AeDataComponents;

@Mixin(LivingEntity.class)
public abstract class PhantomMantleGlideMixin {
    @Inject(method = "canGlideUsing", at = @At("HEAD"), cancellable = true)
    private static void aetherial$mantleEligibility(ItemStack stack, EquipmentSlot slot,
                                                     CallbackInfoReturnable<Boolean> result) {
        if (slot == EquipmentSlot.CHEST && stack.has(AeDataComponents.PHANTOM_GLIDER_WEAR)) {
            // Vanilla checks chestplate damage. The wings' separate pool is the flight limit here.
            result.setReturnValue(AePhantomMantle.canGlide(stack) && stack.has(DataComponents.GLIDER));
        }
    }

    @Inject(method = "canGlide(Z)Z", at = @At("RETURN"), cancellable = true)
    private void aetherial$mantleFlightAttribute(boolean neoConnection, CallbackInfoReturnable<Boolean> result) {
        LivingEntity wearer = (LivingEntity) (Object) this;
        if (!result.getReturnValue() && !wearer.onGround() && !wearer.isPassenger()
                && !wearer.hasEffect(MobEffects.LEVITATION)
                && AePhantomMantle.canGlide(wearer.getItemBySlot(EquipmentSlot.CHEST))) {
            // NeoForge's derived flight attribute still reads chestplate damage. A nearly broken chestplate
            // must not disable intact wings, because its armour and glider have independent wear pools.
            result.setReturnValue(true);
        }
    }

    @Redirect(method = "updateFallFlying", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;onGlideDamage"
            + "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
    private void aetherial$spendWingWear(ItemStack stack, LivingEntity wearer, EquipmentSlot slot) {
        if (slot == EquipmentSlot.CHEST && stack.has(AeDataComponents.PHANTOM_GLIDER_WEAR)
                && wearer.level() instanceof ServerLevel level) {
            AePhantomMantle.damage(level, stack);
        } else {
            stack.onGlideDamage(wearer, slot);
        }
    }
}
