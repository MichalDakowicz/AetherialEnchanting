package aetherial.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

import aetherial.enchant.AeDoubleHook;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeFishingHook;
import aetherial.enchant.DoubleHookChance;
import aetherial.registry.AeAttachments;

@Mixin(FishingRodItem.class)
public class FishingRodEnchantmentsMixin {
    // The hook must remember the rod that cast it. Reading either current hand later lets a plain rod inherit
    // Cinderline by swapping hands before the bobber lands, and loses Cinderline if the original hand changes.
    @WrapOperation(method = "use", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/projectile/Projectile;spawnProjectile("
            + "Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/projectile/Projectile;"))
    private Projectile aetherial$castEnchantments(Projectile projectile, ServerLevel level, ItemStack rod,
                                                  Operation<Projectile> original) {
        if (projectile instanceof FishingHook hook) {
            Player owner = hook.getPlayerOwner();
            var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            boolean enchanted = enchantments
                .get(AeEnchantments.CINDERLINE).map(rod.getEnchantments()::getLevel).orElse(0) > 0;
            ((AeFishingHook) hook).aetherial$setCinderline(enchanted);
            int wranglerLevel = enchantments.get(AeEnchantments.WRANGLER)
                .map(rod.getEnchantments()::getLevel).orElse(0);
            hook.setData(AeAttachments.WRANGLER_LEVEL.get(), wranglerLevel);
            int doubleHookLevel = enchantments.get(AeEnchantments.DOUBLE_HOOK)
                .map(rod.getEnchantments()::getLevel).orElse(0);
            if (owner != null && doubleHookLevel > 0
                && owner.getRandom().nextFloat() < DoubleHookChance.chance(doubleHookLevel)) {
                int lureSpeed = (int) (EnchantmentHelper.getFishingTimeReduction(level, rod, owner) * 20.0F);
                int luck = EnchantmentHelper.getFishingLuckBonus(level, rod, owner);
                FishingHook companion = new FishingHook(owner, level, luck, lureSpeed);
                ((AeFishingHook) companion).aetherial$setCinderline(enchanted);
                companion.setData(AeAttachments.WRANGLER_LEVEL.get(), wranglerLevel);
                companion.setData(AeAttachments.DOUBLE_HOOK_SECONDARY.get(), true);
                Vec3 velocity = hook.getDeltaMovement();
                Vec3 spread = new Vec3(-velocity.z, 0.0, velocity.x).normalize().scale(0.12);
                companion.setDeltaMovement(velocity.add(spread));
                Projectile.spawnProjectile(companion, level, rod);
                ((AeDoubleHook) hook).aetherial$setCompanion(companion);
            }
            Projectile spawned = original.call(projectile, level, rod);
            // Constructing a second FishingHook temporarily replaces player.fishing. Spawn primary last, then
            // restore the server pointer; clients receive the same entity order and keep the primary on reeling.
            if (owner != null) {
                owner.fishing = hook;
            }
            return spawned;
        }
        return original.call(projectile, level, rod);
    }

    @WrapOperation(method = "use", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/projectile/FishingHook;retrieve(Lnet/minecraft/world/item/ItemStack;)I"))
    private int aetherial$reelBitingHook(FishingHook hook, ItemStack rod, Operation<Integer> original) {
        FishingHook companion = ((AeDoubleHook) hook).aetherial$getCompanion();
        if (companion == null || companion.isRemoved()) {
            return original.call(hook, rod);
        }
        boolean primaryBites = ((AeDoubleHook) hook).aetherial$hasBite();
        boolean companionBites = ((AeDoubleHook) companion).aetherial$hasBite();
        // If neither hook has a bite, the click cancels the cast as vanilla does. Otherwise preserve the
        // unreeled hook so each bite can be collected on its own click, even when both bite at once.
        if (!primaryBites && !companionBites) {
            int damage = original.call(companion, rod);
            return damage + original.call(hook, rod);
        }
        ((AeDoubleHook) hook).aetherial$setCompanion(null);
        if (primaryBites) {
            int damage = original.call(hook, rod);
            Player owner = companion.getPlayerOwner();
            if (owner != null) {
                owner.fishing = companion;
            }
            return damage;
        }
        return original.call(companion, rod);
    }
}
