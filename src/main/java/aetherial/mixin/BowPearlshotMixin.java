package aetherial.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import aetherial.enchant.AePearlshot;

@Mixin(BowItem.class)
public class BowPearlshotMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void aetherial$requireRealArrow(Level level, Player player, InteractionHand hand,
                                             CallbackInfoReturnable<InteractionResult> callback) {
        if (AePearlshot.active(player, player.getItemInHand(hand)) && !AePearlshot.hasArrow(player)) {
            callback.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
    private void aetherial$requireRealArrowOnRelease(ItemStack bow, Level level, LivingEntity shooter,
                                                      int remainingTime, CallbackInfoReturnable<Boolean> callback) {
        if (shooter instanceof Player player && AePearlshot.active(player, bow)
                && !AePearlshot.hasArrow(player)) {
            callback.setReturnValue(false);
        }
    }

    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/item/BowItem;draw(Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/List;"))
    private List<ItemStack> aetherial$keepArrowForPearl(ItemStack weapon, ItemStack ammo,
                                                         LivingEntity shooter, Operation<List<ItemStack>> original) {
        if (shooter instanceof Player player && AePearlshot.active(player, weapon)) {
            return List.of(ammo.copyWithCount(1));
        }
        return original.call(weapon, ammo, shooter);
    }
}
