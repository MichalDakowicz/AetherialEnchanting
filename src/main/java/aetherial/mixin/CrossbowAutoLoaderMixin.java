package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import aetherial.enchant.AeAutoLoader;
import aetherial.registry.AeDataComponents;

/** Vanilla clears CHARGED_PROJECTILES inside this method, so tail sees a shot that really happened. */
@Mixin(CrossbowItem.class)
public class CrossbowAutoLoaderMixin {
    @Unique
    private static final ThreadLocal<Boolean> AETHERIAL_WAS_CHARGED = ThreadLocal.withInitial(() -> false);

    @Inject(method = "performShooting", at = @At("HEAD"))
    private void aetherial$rememberCharge(Level level, LivingEntity shooter, InteractionHand hand,
                                          ItemStack weapon, float power, float uncertainty,
                                          LivingEntity targetOverride, CallbackInfo callback) {
        AETHERIAL_WAS_CHARGED.set(CrossbowItem.isCharged(weapon));
    }

    @Inject(method = "performShooting", at = @At("RETURN"))
    private void aetherial$queueAutomaticReload(Level level, LivingEntity shooter, InteractionHand hand,
                                                 ItemStack weapon, float power, float uncertainty,
                                                 LivingEntity targetOverride, CallbackInfo callback) {
        boolean wasCharged = AETHERIAL_WAS_CHARGED.get();
        AETHERIAL_WAS_CHARGED.remove();
        if (wasCharged && shooter instanceof Player player) {
            AeAutoLoader.afterShot(level, player, weapon);
        }
    }

    @Inject(method = "tryLoadProjectiles", at = @At("RETURN"))
    private static void aetherial$resetOnManualReload(LivingEntity shooter, ItemStack weapon,
                                                       CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValue()) {
            // A manual reload starts a fresh chain even when it finishes before the next player tick.
            weapon.remove(AeDataComponents.AUTOLOADER_STATE.get());
        }
    }
}
