package aetherial.enchant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import aetherial.AetherialEnchanting;

/** Repeats vanilla's block/entity pick with only tagged, non-solid foliage removed from the block ray. */
public final class AeClearstrikeTargeting {
    public static final TagKey<Block> FOLIAGE = BlockTags.create(AetherialEnchanting.id("clearstrike_foliage"));

    private AeClearstrikeTargeting() {}

    public static HitResult pick(Player player, Entity camera, float partialTicks, HitResult ordinary) {
        if (camera != player || !(ordinary instanceof BlockHitResult blocked)
                || !passable(player.level(), blocked.getBlockPos()) || !holdingClearstrike(player)) {
            return ordinary;
        }

        ItemStack weapon = player.getMainHandItem();
        AttackRange range = player.getAttackRangeWith(weapon);
        double reach = range.effectiveMaxRange(player) + range.hitboxMargin();
        Vec3 from = camera.getEyePosition(partialTicks);
        Vec3 direction = camera.getViewVector(partialTicks);
        Vec3 to = from.add(direction.scale(reach));
        BlockHitResult nextBlock = clipIgnoringFoliage(player.level(), camera, from, to);
        double blockDistanceSq = nextBlock.getType() == HitResult.Type.MISS
            ? reach * reach : from.distanceToSqr(nextBlock.getLocation());
        AABB search = camera.getBoundingBox().expandTowards(direction.scale(reach)).inflate(1.0);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(camera, from, to, search,
            EntitySelector.CAN_BE_PICKED, blockDistanceSq);
        if (entity == null || !(entity.getEntity() instanceof LivingEntity)
                || from.distanceToSqr(entity.getLocation()) >= blockDistanceSq
                || !range.isInRange(player, entity.getLocation())) {
            return ordinary;
        }
        return entity;
    }

    private static boolean holdingClearstrike(Player player) {
        ItemStack weapon = player.getMainHandItem();
        if (!weapon.is(ItemTags.SWORDS) && !weapon.is(ItemTags.AXES)) {
            return false;
        }
        Holder<Enchantment> enchantment = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.CLEARSTRIKE);
        return weapon.getEnchantmentLevel(enchantment) > 0;
    }

    private static boolean passable(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(FOLIAGE) && state.getCollisionShape(level, pos).isEmpty();
    }

    private static BlockHitResult clipIgnoringFoliage(Level level, Entity camera, Vec3 from, Vec3 to) {
        ClipContext clip = new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, camera);
        return BlockGetter.traverseBlocks(from, to, clip, (context, pos) -> {
            if (passable(level, pos)) {
                return null;
            }
            BlockState state = level.getBlockState(pos);
            return level.clipWithInteractionOverride(from, to, pos, context.getBlockShape(state, level, pos), state);
        }, context -> {
            Vec3 reverse = from.subtract(to);
            return BlockHitResult.miss(to,
                Direction.getApproximateNearest(reverse.x, reverse.y, reverse.z), BlockPos.containing(to));
        });
    }
}
