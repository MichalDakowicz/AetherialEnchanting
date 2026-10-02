package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;

import aetherial.enchant.AeAimAssist;
import aetherial.enchant.AeAimAssistArrow;
import aetherial.enchant.AeAimAssistShot;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AimAssistMath;
import net.minecraft.world.phys.Vec3;

/** Launch hook runs after vanilla has shot each arrow; an entity-join hook would also retarget loaded arrows. */
@Mixin(Projectile.class)
public class ProjectileAimAssistMixin {
    @Inject(method = "applyOnProjectileSpawned", at = @At("TAIL"))
    private void aetherial$lockAimAssist(ServerLevel level, ItemStack ammo, CallbackInfo callback) {
        Projectile projectile = (Projectile)(Object)this;
        if (!(projectile instanceof AbstractArrow arrow) || !(arrow.getOwner() instanceof Player shooter)) {
            return;
        }
        ItemStack weapon = arrow.getWeaponItem();
        int enchantmentLevel = weapon == null || !weapon.is(AeEnchantments.AIM_ASSIST_ENCHANTABLE)
            ? 0 : AeAimAssist.level(level, weapon);
        if (enchantmentLevel > 0 && AeAimAssistShot.lockFailed(shooter, level.getGameTime())) {
            Vec3 velocity = arrow.getDeltaMovement();
            AimAssistMath.Direction offCourse = AeAimAssistShot.deviate(shooter, level.getGameTime(),
                new AimAssistMath.Direction(velocity.x, velocity.y, velocity.z));
            arrow.setDeltaMovement(offCourse.x(), offCourse.y(), offCourse.z());
            return;
        }
        var target = AeAimAssist.target(level, shooter, weapon, enchantmentLevel);
        if (target != null) {
            ((AeAimAssistArrow)arrow).aetherial$lockTarget(target, enchantmentLevel);
        }
    }
}
