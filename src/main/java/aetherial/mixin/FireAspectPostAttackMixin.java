package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentTarget;

import aetherial.enchant.AeFireAspectSpread;

@Mixin(Enchantment.class)
public class FireAspectPostAttackMixin {
    // TAIL keeps vanilla's own 12-second ignition as the anchor. A damage-event hook would run too early
    // and would synthesize fire for Echo/Arcing hurtServer calls that never dispatch post_attack.
    @Inject(
        method = "doPostAttack(Lnet/minecraft/server/level/ServerLevel;ILnet/minecraft/world/item/enchantment/"
            + "EnchantedItemInUse;Lnet/minecraft/world/item/enchantment/EnchantmentTarget;"
            + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V",
        at = @At("TAIL"))
    private void aetherial$spreadFireAspect(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item,
                                             EnchantmentTarget forTarget, Entity victim, DamageSource source,
                                             CallbackInfo ci) {
        AeFireAspectSpread.afterPostAttack((Enchantment) (Object) this, level, enchantmentLevel,
            item, forTarget, victim, source);
    }
}
