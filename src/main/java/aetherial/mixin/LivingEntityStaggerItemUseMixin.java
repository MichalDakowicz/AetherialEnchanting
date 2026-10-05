package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hold the actual draw counter; goal timers alone do not slow bow/crossbow charging. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityStaggerItemUseMixin {
    @Inject(method = "updateUsingItem", at = @At("HEAD"), cancellable = true)
    private void aetherial$holdMobWeaponDraw(ItemStack useItem, CallbackInfo callback) {
        if ((Object) this instanceof Mob mob && !mob.level().isClientSide()
                && (useItem.getItem() instanceof BowItem || useItem.getItem() instanceof CrossbowItem)
                && AeStagger.holdAttackTick(mob)) {
            callback.cancel();
        }
    }
}
