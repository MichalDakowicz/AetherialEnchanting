package aetherial.mixin;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;

/**
 * Vanilla's volley loop, for Landmark's gametests alone: a bow's Multishot volley fired with no spread, so each real
 * arrow can be held to its predicted path.
 *
 * <p>An invoker rather than {@code BowItem.releaseUsing}, because the release hard-codes an uncertainty of one, and a
 * random spread would leave nothing exact to compare; and rather than a copy of the loop in the test, because the
 * loop's angle arithmetic is exactly what the test is there to check {@code LandmarkSpread} against.
 */
@Mixin(ProjectileWeaponItem.class)
public interface ProjectileWeaponShootInvoker {
    @Invoker("shoot")
    void aetherial$shoot(ServerLevel level, LivingEntity shooter, InteractionHand hand, ItemStack weapon,
                         List<ItemStack> projectiles, float power, float uncertainty, boolean isCrit,
                         @Nullable LivingEntity targetOverride);
}
