package aetherial.enchant;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Selects one visible living target at release, shared with the shooter's aiming outline. */
public final class AeAimAssist {
    private AeAimAssist() {}

    public static int level(Level world, ItemStack weapon) {
        if (weapon.isEmpty()) {
            return 0;
        }
        return world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.AIM_ASSIST).map(weapon.getEnchantments()::getLevel).orElse(0);
    }

    public static double range(Level world, ItemStack weapon) {
        int power = world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(Enchantments.POWER).map(weapon.getEnchantments()::getLevel).orElse(0);
        return AimAssistMath.range(power);
    }

    public static LivingEntity target(Level world, Player shooter, ItemStack weapon, int enchantmentLevel) {
        if (enchantmentLevel <= 0) {
            return null;
        }
        double range = range(world, weapon);
        Vec3 eye = shooter.getEyePosition();
        // Bow release reads current rotation, while an interpolated view can lag a quick aim change by a tick.
        Vec3 look = shooter.getLookAngle().normalize();
        AABB reach = new AABB(eye, eye).inflate(range);
        LivingEntity chosen = null;
        double bestDot = Math.cos(Math.toRadians(AimAssistMath.coneDegrees(enchantmentLevel)));
        double bestDistance = Double.POSITIVE_INFINITY;

        for (LivingEntity candidate : world.getEntitiesOfClass(LivingEntity.class, reach,
                entity -> entity != shooter && entity.isAlive() && !entity.isSpectator())) {
            AABB box = candidate.getBoundingBox();
            Vec3 centerOffset = box.getCenter().subtract(eye);
            double distance = centerOffset.lengthSqr();
            if (distance > range * range || distance < 1.0E-8) {
                continue;
            }
            // Measure the nearest point on the hitbox to the sight line. A crosshair already on a tall or
            // wide mob should count as aligned even when its geometric center sits outside a narrow cone.
            Vec3 sightPoint = eye.add(look.scale(Math.clamp(look.dot(centerOffset), 0.0, range)));
            Vec3 offset = new Vec3(
                Math.clamp(sightPoint.x, box.minX, box.maxX),
                Math.clamp(sightPoint.y, box.minY, box.maxY),
                Math.clamp(sightPoint.z, box.minZ, box.maxZ)).subtract(eye);
            double dot = look.dot(offset.normalize());
            if (!AimAssistMath.insideCone(dot, enchantmentLevel)
                    || dot < bestDot || !shooter.hasLineOfSight(candidate)) {
                continue;
            }
            // A closer target wins exact angular ties, so query iteration order cannot change the lock.
            if (dot > bestDot || distance < bestDistance) {
                chosen = candidate;
                bestDot = dot;
                bestDistance = distance;
            }
        }
        return chosen;
    }
}
