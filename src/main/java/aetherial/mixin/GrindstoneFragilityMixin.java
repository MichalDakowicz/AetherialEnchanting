package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import aetherial.enchant.AeFragility;

@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneFragilityMixin {
    @Inject(method = "mergeItems", at = @At("HEAD"), cancellable = true)
    private void aetherial$forbidCombiningRepair(ItemStack first, ItemStack second,
                                                CallbackInfoReturnable<ItemStack> result) {
        // A curse on the second input is transferred after repair. Refusing the merge closes that loophole
        // without blocking the one-input disenchantment, which must still preserve Fragility.
        if (AeFragility.has(first) || AeFragility.has(second)) result.setReturnValue(ItemStack.EMPTY);
    }
}
