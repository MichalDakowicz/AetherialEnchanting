package aetherial.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeFishingHook;
import aetherial.registry.AeAttachments;

@Mixin(FishingRodItem.class)
public class FishingRodEnchantmentsMixin {
    // The hook must remember the rod that cast it. Reading either current hand later lets a plain rod inherit
    // Cinderline by swapping hands before the bobber lands, and loses Cinderline if the original hand changes.
    @WrapOperation(method = "use", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/projectile/Projectile;spawnProjectile("
            + "Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/projectile/Projectile;"))
    private Projectile aetherial$markCinderline(Projectile projectile, ServerLevel level, ItemStack rod,
                                                 Operation<Projectile> original) {
        if (projectile instanceof FishingHook hook) {
            var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            boolean enchanted = enchantments
                .get(AeEnchantments.CINDERLINE).map(rod.getEnchantments()::getLevel).orElse(0) > 0;
            ((AeFishingHook) hook).aetherial$setCinderline(enchanted);
            int wranglerLevel = enchantments.get(AeEnchantments.WRANGLER)
                .map(rod.getEnchantments()::getLevel).orElse(0);
            hook.setData(AeAttachments.WRANGLER_LEVEL.get(), wranglerLevel);
            int doubleHookLevel = enchantments.get(AeEnchantments.DOUBLE_HOOK)
                .map(rod.getEnchantments()::getLevel).orElse(0);
            hook.setData(AeAttachments.DOUBLE_HOOK_LEVEL.get(), doubleHookLevel);
        }
        return original.call(projectile, level, rod);
    }
}
