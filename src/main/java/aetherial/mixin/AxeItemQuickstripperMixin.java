package aetherial.mixin;

import aetherial.enchant.AeQuickstripper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AxeItem.class)
public class AxeItemQuickstripperMixin {
    @WrapOperation(method = "useOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;setBlock("
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean aetherial$startQuickstripperHold(Level world, BlockPos pos, BlockState replacement,
        int flags, Operation<Boolean> original, @Local(argsOnly = true) UseOnContext context) {
        BlockState old = world.getBlockState(pos);
        boolean changed = original.call(world, pos, replacement, flags);
        if (changed) AeQuickstripper.begin(context, old, replacement);
        return changed;
    }
}
