package aetherial.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import aetherial.enchant.AeInsight;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntity.class)
public class LivingEntityInsightLootMixin {
    @WrapOperation(method = "die", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;dropAllDeathLoot("
            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void aetherial$markInsightDeathSource(LivingEntity victim, ServerLevel level, DamageSource source,
                                                   Operation<Void> original) {
        // The XP event does not carry the killing damage source. Keep the source only while vanilla drops
        // this death's loot, so a nested secondary hit on the same victim cannot claim the direct melee bonus.
        AeInsight.duringDeathLoot(source, () -> original.call(victim, level, source));
    }
}
