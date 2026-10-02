package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import aetherial.enchant.AeAimAssistArrow;
import aetherial.enchant.AimAssistLock;
import aetherial.enchant.AimAssistMath;
import aetherial.enchant.AimAssistRouting;
import aetherial.registry.AeAttachments;

/** Arrow motion and impacts; attachment holds the lock because NeoForge rejects foreign synced entity fields. */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowAimAssistMixin implements AeAimAssistArrow {
    @Override
    public void aetherial$lockTarget(LivingEntity target, int level) {
        ((AbstractArrow)(Object)this).setData(AeAttachments.AIM_ASSIST_LOCK.get(),
            new AimAssistLock(target.getUUID(), target.getId(), level, false));
    }

    @Override
    public int aetherial$targetId() {
        AimAssistLock lock = ((AbstractArrow)(Object)this).getExistingDataOrNull(AeAttachments.AIM_ASSIST_LOCK.get());
        return lock == null ? -1 : lock.targetId();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$steer(CallbackInfo callback) {
        AbstractArrow arrow = (AbstractArrow)(Object)this;
        if (!(arrow.level() instanceof ServerLevel level) || arrow.isNoPhysics()) {
            return;
        }
        AimAssistLock lock = arrow.getExistingDataOrNull(AeAttachments.AIM_ASSIST_LOCK.get());
        if (lock == null || !lock.active()) {
            return;
        }
        Entity entity = level.getEntity(lock.target());
        if (!(entity instanceof LivingEntity target) || !target.isAlive()) {
            this.aetherial$clearTarget();
            return;
        }
        if (lock.targetId() != target.getId()) {
            lock = lock.withTargetId(target.getId());
            arrow.setData(AeAttachments.AIM_ASSIST_LOCK.get(), lock);
        }
        if (lock.coasting()) {
            return;
        }
        if (target.getBoundingBox().distanceToSqr(arrow.position()) <= 36.0) {
            // Final six blocks use normal ballistics, and the saved flag prevents re-homing if target flees.
            arrow.setData(AeAttachments.AIM_ASSIST_LOCK.get(), lock.coast());
            return;
        }
        Vec3 velocity = arrow.getDeltaMovement();
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        if (velocity.lengthSqr() < 1.0E-8 || !AimAssistRouting.clear(level, arrow, arrow.position(), targetCenter)) {
            return;
        }
        Vec3 desired = targetCenter.subtract(arrow.position());
        AimAssistMath.Direction turned = AimAssistMath.turn(
            new AimAssistMath.Direction(velocity.x, velocity.y, velocity.z),
            new AimAssistMath.Direction(desired.x, desired.y, desired.z),
            AimAssistMath.turnDegrees(lock.level()));
        Vec3 next = arrow.position().add(turned.x(), turned.y(), turned.z());
        if (!AimAssistRouting.clear(level, arrow, arrow.position(), next)) {
            return;
        }
        arrow.setDeltaMovement(turned.x(), turned.y(), turned.z());
    }

    @Inject(method = "onHitEntity", at = @At("TAIL"))
    private void aetherial$targetHit(EntityHitResult hit, CallbackInfo callback) {
        AbstractArrow arrow = (AbstractArrow)(Object)this;
        AimAssistLock lock = arrow.getExistingDataOrNull(AeAttachments.AIM_ASSIST_LOCK.get());
        if (lock != null && hit.getEntity().getUUID().equals(lock.target())) {
            this.aetherial$clearTarget();
        }
    }

    @Inject(method = "onHitBlock", at = @At("TAIL"))
    private void aetherial$groundHit(BlockHitResult hit, CallbackInfo callback) {
        this.aetherial$clearTarget();
    }

    private void aetherial$clearTarget() {
        AbstractArrow arrow = (AbstractArrow)(Object)this;
        if (arrow.hasData(AeAttachments.AIM_ASSIST_LOCK.get())) {
            arrow.setData(AeAttachments.AIM_ASSIST_LOCK.get(), AimAssistLock.EMPTY);
        }
    }
}
