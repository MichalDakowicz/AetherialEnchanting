package aetherial.mixin;

import aetherial.enchant.AeQuickstripper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public class ItemQuickstripperMixin {
    @Inject(method = "getUseDuration", at = @At("RETURN"), cancellable = true)
    private void aetherial$quickstripperUseDuration(ItemStack stack, LivingEntity user,
                                                     CallbackInfoReturnable<Integer> result) {
        if ((Object) this instanceof AxeItem && AeQuickstripper.isEnchantedAxe(user, stack)) {
            result.setReturnValue(AeQuickstripper.USE_DURATION);
        }
    }

    @Inject(method = "onUseTick", at = @At("HEAD"))
    private void aetherial$quickstripperTick(Level world, LivingEntity user, ItemStack stack,
                                              int ticksRemaining, CallbackInfo callback) {
        if ((Object) this instanceof AxeItem) AeQuickstripper.tick(world, user, stack, ticksRemaining);
    }
}
