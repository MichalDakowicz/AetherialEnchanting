package aetherial.enchant;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentTarget;
import net.minecraft.world.item.enchantment.Enchantments;

/** Adds a single short fire ring after the native Fire Aspect III ignition has run. */
public final class AeFireAspectSpread {
    public static final double RADIUS = 1.5;
    public static final float NEIGHBOR_SECONDS = 4.0F;

    private static boolean spreading;

    private AeFireAspectSpread() {}

    public static void afterPostAttack(Enchantment enchantment, ServerLevel level, int enchantmentLevel,
                                       EnchantedItemInUse item, EnchantmentTarget forTarget, Entity victim,
                                       DamageSource source) {
        if (spreading || enchantmentLevel != 3 || forTarget != EnchantmentTarget.ATTACKER
                || !source.isDirect() || !(victim instanceof Mob primary) || !primary.isOnFire()
                || !(source.getEntity() instanceof LivingEntity attacker)
                || item.owner() != attacker) {
            return;
        }
        // Vanilla Fire Aspect is a direct-source post_attack Ignite. Checking its registered instance here
        // means a different ignition effect cannot quietly acquire this over-cap perk.
        boolean fireAspect = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(Enchantments.FIRE_ASPECT).map(holder -> holder.value() == enchantment).orElse(false);
        if (!fireAspect) return;

        boolean hostilePrimary = primary instanceof Enemy;
        spreading = true;
        try {
            // igniteForSeconds does not dispatch post_attack. The guard also protects against a mod that
            // synchronously attacks from its ignition callback and would otherwise turn this into a chain.
            for (Mob other : level.getEntitiesOfClass(Mob.class, primary.getBoundingBox().inflate(RADIUS),
                    mob -> mob != primary && mob.isAlive() && !mob.fireImmune()
                        && (!hostilePrimary || mob instanceof Enemy)
                        && !attacker.isAlliedTo(mob) && !mob.isAlliedTo(attacker)
                        && mob.distanceToSqr(primary) <= RADIUS * RADIUS)) {
                other.igniteForSeconds(NEIGHBOR_SECONDS);
            }
        } finally {
            spreading = false;
        }
    }
}
