package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import aetherial.enchant.AeFragility;

@Mixin(RepairItemRecipe.class)
public abstract class RepairItemFragilityMixin {
    @Inject(method = "canCombine", at = @At("HEAD"), cancellable = true)
    private static void aetherial$forbidCraftingRepair(ItemStack first, ItemStack second,
                                                      CallbackInfoReturnable<Boolean> result) {
        // Crafting applies damage to a fresh unenchanted stack before transferring curses, so guarding
        // the setter alone cannot protect this path. Reject both matches and assembly through their helper.
        if (AeFragility.has(first) || AeFragility.has(second)) result.setReturnValue(false);
    }
}
