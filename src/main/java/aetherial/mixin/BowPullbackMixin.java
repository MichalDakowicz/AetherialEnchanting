package aetherial.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;

import aetherial.enchant.AePullbackArrow;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.PullbackPower;
import aetherial.enchant.PullbackShotContext;

@Mixin(BowItem.class)
public class BowPullbackMixin {
    // Change the shot's velocity argument after vanilla decides full draw and critical status. Replacing
    // getPowerForTime would make overdraw power greater than one, turning vanilla's pow == 1 critical check off.
    @WrapOperation(
        method = "releaseUsing",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BowItem;shoot("
            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;"
            + "Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;Ljava/util/List;"
            + "FFZLnet/minecraft/world/entity/LivingEntity;)V"))
    private void aetherial$pullbackVelocity(BowItem bowItem, ServerLevel level, LivingEntity shooter,
                                            InteractionHand hand, ItemStack bow, List<ItemStack> projectiles,
                                            float velocity, float uncertainty, boolean critical,
                                            LivingEntity target, Operation<Void> original,
                                            @Local(argsOnly = true) int remainingTime) {
        int enchantmentLevel = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.PULLBACK).map(bow.getEnchantments()::getLevel).orElse(0);
        int heldTicks = bowItem.getUseDuration(bow, shooter) - remainingTime;
        float speed = velocity * PullbackPower.multiplier(enchantmentLevel, heldTicks);
        float damageScale = PullbackPower.damageVelocityScale(enchantmentLevel, heldTicks);
        // The charge is available here but not in shootProjectile. Scope it to vanilla's synchronous
        // projectile loop, then restore it even if another mod's projectile hook throws.
        PullbackShotContext.duringShot(damageScale, () ->
            original.call(bowItem, level, shooter, hand, bow, projectiles,
                speed, uncertainty, critical, target));
    }

    @WrapOperation(method = "shootProjectile", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/projectile/Projectile;shootFromRotation("
            + "Lnet/minecraft/world/entity/Entity;FFFFF)V"))
    private void aetherial$markArrowDamage(Projectile projectile, Entity shooter, float xRot, float yRot,
                                           float yRotOffset, float power, float uncertainty,
                                           Operation<Void> original) {
        if (projectile instanceof AePullbackArrow arrow) {
            arrow.aetherial$setDamageVelocityScale(PullbackShotContext.damageScale());
        }
        original.call(projectile, shooter, xRot, yRot, yRotOffset, power, uncertainty);
    }
}
