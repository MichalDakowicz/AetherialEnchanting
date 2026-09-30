package aetherial.enchant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;
import aetherial.registry.AeAttachments;

public final class AeRisen {
    private AeRisen() {}

    public static void died(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof Mob victim) || !(victim.level() instanceof ServerLevel level)
                || victim.getData(AeAttachments.RISEN_RETURNED) || AeNativePowerHandler.isInsideOwnDamage()
                || victim instanceof WitherBoss || victim instanceof EnderDragon || victim.is(Tags.EntityTypes.BOSSES)) return;
        if (!(source.getEntity() instanceof LivingEntity)
                || !(source.getDirectEntity() instanceof AbstractArrow
                    || source.getDirectEntity() == source.getEntity())) return;
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || !weapon.is(AeEnchantments.RISEN_ENCHANTABLE)
                || AeEnchantmentLevels.of(level, weapon, AeEnchantments.RISEN) <= 0) return;
        EntityType<? extends Mob> type = counterpart(victim);
        if (type == null || !AeCurseDice.triggers(level)) return;
        Mob risen = type.create(level, EntitySpawnReason.CONVERSION);
        if (risen == null) return;
        // Creating a new mob rather than copying NBT avoids duplicating dropped equipment and loot seeds.
        // The marker serializes with the replacement, so saving and loading cannot buy another return.
        risen.setData(AeAttachments.RISEN_RETURNED, true);
        risen.setPos(victim.position());
        risen.setYRot(victim.getYRot());
        risen.setPersistenceRequired();
        if (risen instanceof Zombie zombie) zombie.setBaby(victim.isBaby());
        if (victim instanceof Villager villager && risen instanceof ZombieVillager zombieVillager) {
            zombieVillager.setVillagerData(villager.getVillagerData());
        }
        level.addFreshEntity(risen);
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends Mob> counterpart(Mob victim) {
        if (victim instanceof Zombie) return (EntityType<? extends Mob>) victim.getType();
        if (victim.getType() == EntityTypes.VILLAGER) return EntityTypes.ZOMBIE_VILLAGER;
        if (victim.getType() == EntityTypes.PIGLIN) return EntityTypes.ZOMBIFIED_PIGLIN;
        if (victim.getType() == EntityTypes.HORSE) return EntityTypes.ZOMBIE_HORSE;
        return null;
    }
}
