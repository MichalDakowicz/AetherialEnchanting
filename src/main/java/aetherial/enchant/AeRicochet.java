package aetherial.enchant;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import aetherial.mixin.AbstractArrowDamageAccessor;
import aetherial.registry.AeAttachments;
import aetherial.registry.AeDataComponents;

/** Chains a fired arrow to the nearest visible living target after each eligible impact. */
public final class AeRicochet {
    public static final double RANGE = 12.0;
    private static final Map<AbstractArrow, ItemStack> FIRING_WEAPONS = new WeakHashMap<>();

    private AeRicochet() {}

    /** Called from ArrowLooseEvent, while the actual bow is still available before arrow snapshotting. */
    public static void markFiringWeapon(ServerLevel level, ItemStack weapon) {
        if (AeEnchantmentLevels.of(level, weapon, AeEnchantments.RICOCHET) > 0
                && weapon.get(AeDataComponents.RICOCHET_WEAPON_ID.get()) == null) {
            weapon.set(AeDataComponents.RICOCHET_WEAPON_ID.get(), UUID.randomUUID());
        }
    }

    public static void launched(ServerLevel level, AbstractArrow arrow) {
        if (!(arrow.getOwner() instanceof Player shooter)) {
            return;
        }
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon == null) {
            return;
        }
        int enchantmentLevel = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.RICOCHET).map(weapon.getEnchantments()::getLevel).orElse(0);
        if (enchantmentLevel > 0) {
            Optional<UUID> weaponId = Optional.ofNullable(weapon.get(AeDataComponents.RICOCHET_WEAPON_ID.get()));
            arrow.setData(AeAttachments.RICOCHET_STATE.get(),
                new RicochetState(enchantmentLevel, enchantmentLevel, weaponId));
            weaponId.ifPresent(id -> {
                ItemStack liveWeapon = inventorySource(shooter, id);
                if (liveWeapon != null) FIRING_WEAPONS.put(arrow, liveWeapon);
            });
        }
    }

    private static ItemStack inventorySource(Player shooter, UUID id) {
        for (int slot = 0; slot < shooter.getInventory().getContainerSize(); slot++) {
            ItemStack candidate = shooter.getInventory().getItem(slot);
            if (id.equals(candidate.get(AeDataComponents.RICOCHET_WEAPON_ID.get()))) return candidate;
        }
        return null;
    }

    private static ItemStack liveSource(AbstractArrow arrow, Player shooter, RicochetState state) {
        ItemStack cached = FIRING_WEAPONS.get(arrow);
        if (cached != null && state.weaponId().filter(id -> id.equals(
                cached.get(AeDataComponents.RICOCHET_WEAPON_ID.get()))).isPresent()) {
            return cached;
        }
        if (state.weaponId().isEmpty()) return null;
        ItemStack found = inventorySource(shooter, state.weaponId().get());
        if (found != null) {
            FIRING_WEAPONS.put(arrow, found);
        }
        return found;
    }

    public static boolean hitBlock(AbstractArrow arrow, BlockHitResult hit, double speed) {
        Vec3 face = new Vec3(hit.getDirection().getStepX(), hit.getDirection().getStepY(),
            hit.getDirection().getStepZ());
        return bounce(arrow, hit.getLocation().add(face.scale(0.2)), speed, null);
    }

    public static boolean hitLiving(AbstractArrow arrow, Entity hit, Vec3 location, double speed) {
        return hit instanceof LivingEntity && bounce(arrow, location, speed, hit);
    }

    private static boolean bounce(AbstractArrow arrow, Vec3 origin, double speed, Entity exclude) {
        if (!(arrow.level() instanceof ServerLevel level) || speed <= 0.0) {
            return false;
        }
        RicochetState state = arrow.getExistingDataOrNull(AeAttachments.RICOCHET_STATE.get());
        if (state == null || state.remaining() == 0 || !(arrow.getOwner() instanceof Player shooter)) {
            return false;
        }
        LivingEntity target = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(origin, origin).inflate(RANGE),
                mob -> mob.isAlive() && mob != shooter && mob != exclude && !mob.isSpectator()
                    && mob.getBoundingBox().distanceToSqr(origin) <= RANGE * RANGE)
            .stream()
            .filter(mob -> level.clip(new ClipContext(origin, mob.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, arrow)).getType() == HitResult.Type.MISS)
            .min(Comparator.comparingDouble(mob -> mob.getBoundingBox().distanceToSqr(origin)))
            .orElse(null);
        if (target == null) {
            return false;
        }
        ItemStack liveWeapon = liveSource(arrow, shooter, state);
        if (state.remaining() == state.level()) {
            ItemStack used = liveWeapon != null ? liveWeapon : arrow.getWeaponItem();
            if (used != null && AeBacklashRoll.roll(level.registryAccess(), used,
                    BacklashAction.PROJECTILE_REDIRECT, AeBacklashDice.of(level),
                    enchantment -> enchantment.is(AeEnchantments.RICOCHET))
                    .has(BacklashFlavour.RICOCHET_LOST)) {
                arrow.setData(AeAttachments.RICOCHET_STATE.get(), state.stopped());
                return false;
            }
        }
        ItemStack ammo = arrow.getPickupItemStackOrigin().copyWithCount(1);
        ItemStack weapon = arrow.getWeaponItem();
        ArrowItem arrowItem = ammo.getItem() instanceof ArrowItem item ? item : (ArrowItem)Items.ARROW;
        AbstractArrow next = arrowItem.createArrow(level, ammo, shooter, weapon);
        next.setPos(origin);
        next.pickup = arrow.pickup;
        next.setBaseDamage(((AbstractArrowDamageAccessor)arrow).aetherial$getBaseDamage());
        next.setCritArrow(arrow.isCritArrow());
        Vec3 direction = target.getBoundingBox().getCenter().subtract(origin).normalize();
        Projectile.spawnProjectile(next, level, ammo,
            projectile -> projectile.shoot(direction.x, direction.y, direction.z, (float)speed, 0.0F));
        next.setData(AeAttachments.RICOCHET_STATE.get(), state.bounced());
        if (liveWeapon != null) FIRING_WEAPONS.put(next, liveWeapon);
        RecallState recall = arrow.getExistingDataOrNull(AeAttachments.RECALL_STATE.get());
        if (recall != null) {
            next.setData(AeAttachments.RECALL_STATE.get(), recall);
            arrow.setData(AeAttachments.RECALL_STATE.get(), recall.withAttempted());
        }
        arrow.discard();
        return true;
    }
}
