package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.item.ItemStack;
import aetherial.enchant.AeFragility;

@Mixin(ItemStack.class)
public abstract class ItemStackFragilityMixin {
    @Inject(method = "setDamageValue", at = @At("HEAD"), cancellable = true)
    private void aetherial$forbidRepair(int value, CallbackInfo callback) {
        ItemStack stack = (ItemStack) (Object) this;
        // A common setter guard also covers mod repair and forced incompatible enchantments. Increasing
        // damage remains legal, and this touches no integrity component.
        if (value < stack.getDamageValue() && AeFragility.has(stack)) callback.cancel();
    }
}
