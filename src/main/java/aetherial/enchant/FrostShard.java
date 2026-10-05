package aetherial.enchant;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A finite physical ice splinter: near misses and walls now matter instead of an instant radius hit. */
public final class FrostShard extends ThrowableProjectile {
    public static final int MAX_LIFETIME = 30;
    private Vec3 origin = Vec3.ZERO;
    private UUID shatteredTarget;
    private float damage = 2.0F;
    private double radius = 3.0;
    private int lifetime;

    public FrostShard(EntityType<? extends FrostShard> type, Level level) {
        super(type, level);
    }

    public void launch(Player owner, LivingEntity target, Vec3 velocity, float damage, double radius) {
        this.setOwner(owner);
        this.origin = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
        this.shatteredTarget = target.getUUID();
        this.damage = Math.max(0.0F, damage);
        this.radius = Math.clamp(radius, 0.0, 32.0);
        this.setPos(this.origin);
        this.setDeltaMovement(velocity);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        // Vanilla throwables hide their first two ticks close to the camera. This burst begins beside the
        // melee attacker, so retaining that rule would hide the most important part of the shatter.
        return distance < 4096.0;
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide() && (++this.lifetime > MAX_LIFETIME
                || this.position().distanceToSqr(this.origin) > this.radius * this.radius
                || !this.level().hasChunkAt(BlockPos.containing(this.position().add(this.getDeltaMovement()))))) {
            this.discard();
            return;
        }
        super.tick();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        Entity owner = this.getOwner();
        return entity instanceof LivingEntity living && entity != owner
            && !entity.getUUID().equals(this.shatteredTarget) && !AeFrostbite.isBoss(living)
            && (owner == null || !owner.isAlliedTo(entity)) && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (this.level() instanceof ServerLevel level && hit.getEntity() instanceof LivingEntity living) {
            // A thrown source preserves player credit without pretending the splinter is another primary
            // melee attack. Native invulnerability frames prevent a burst from stacking eight instant hits.
            living.hurtServer(level, level.damageSources().thrown(this, this.getOwner()), this.damage);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY(), this.getZ(),
                4, 0.06, 0.06, 0.06, 0.015);
            this.discard();
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putDouble("origin_x", this.origin.x);
        output.putDouble("origin_y", this.origin.y);
        output.putDouble("origin_z", this.origin.z);
        output.putFloat("shard_damage", this.damage);
        output.putDouble("shard_radius", this.radius);
        output.putInt("shard_age", this.lifetime);
        if (this.shatteredTarget != null) output.store("shattered_target", net.minecraft.core.UUIDUtil.CODEC, this.shatteredTarget);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.origin = new Vec3(input.getDoubleOr("origin_x", this.getX()),
            input.getDoubleOr("origin_y", this.getY()), input.getDoubleOr("origin_z", this.getZ()));
        this.damage = Math.clamp(input.getFloatOr("shard_damage", 2.0F), 0.0F, 100.0F);
        this.radius = Math.clamp(input.getDoubleOr("shard_radius", 3.0), 0.0, 32.0);
        this.lifetime = Math.max(0, input.getIntOr("shard_age", 0));
        this.shatteredTarget = input.read("shattered_target", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
    }
}
