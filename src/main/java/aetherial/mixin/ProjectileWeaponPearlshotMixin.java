package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;

import aetherial.enchant.AePearlshot;

@Mixin(ProjectileWeaponItem.class)
public class ProjectileWeaponPearlshotMixin {
    @Inject(method = "createProjectile", at = @At("HEAD"), cancellable = true)
    private void aetherial$replaceBowArrow(Level level, LivingEntity shooter, ItemStack weapon,
                                            ItemStack ammo, boolean critical,
                                            CallbackInfoReturnable<Projectile> callback) {
        if ((Object)this instanceof BowItem && level instanceof ServerLevel serverLevel
                && shooter instanceof Player player && AePearlshot.active(player, weapon)) {
            callback.setReturnValue(AePearlshot.create(serverLevel, player));
        }
    }
}
