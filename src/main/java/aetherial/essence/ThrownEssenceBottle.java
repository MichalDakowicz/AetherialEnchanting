package aetherial.essence;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import aetherial.AeColours;
import aetherial.registry.AeEntities;
import aetherial.registry.AeItems;

/** A familiar experience-bottle flight that scatters essence rather than vanilla experience. */
public final class ThrownEssenceBottle extends ThrowableItemProjectile {
    public ThrownEssenceBottle(EntityType<? extends ThrownEssenceBottle> type, Level level) {
        super(type, level);
    }

    public ThrownEssenceBottle(Level level, LivingEntity owner, ItemStack stack) {
        super(AeEntities.THROWN_ESSENCE_BOTTLE.get(), owner, level, stack);
    }

    public ThrownEssenceBottle(Level level, double x, double y, double z, ItemStack stack) {
        super(AeEntities.THROWN_ESSENCE_BOTTLE.get(), x, y, z, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return AeItems.ESSENCE_BOTTLE.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.07;
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (this.level() instanceof ServerLevel level) {
            level.levelEvent(2002, this.blockPosition(), AeColours.AETHERIAL);
            EssenceOrb.award(level, hit.getLocation(), 3 + this.random.nextInt(5) + this.random.nextInt(5));
            this.discard();
        }
    }
}
