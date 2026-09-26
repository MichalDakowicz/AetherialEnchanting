package aetherial.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import aetherial.enchant.AePilferHandler;

/** Damage events cannot identify sweeps: vanilla gives them the primary strike's player_attack source. */
@Mixin(Player.class)
public class PlayerSweepAttackMixin {
    // Wrap only the hurt call, preserving other mods' wrappers and restoring the scope even if damage throws.
    // NeoForge's five-argument overload owns the loop; the deprecated four-argument overload forwards to it.
    @WrapOperation(
        method = "doSweepAttack(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/damagesource/"
            + "DamageSource;FLnet/minecraft/world/phys/AABB;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hurtServer("
            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean aetherial$markSweepDamage(LivingEntity target, ServerLevel level, DamageSource source,
                                               float amount, Operation<Boolean> original) {
        return AePilferHandler.duringSweep(() -> original.call(target, level, source, amount));
    }
}
