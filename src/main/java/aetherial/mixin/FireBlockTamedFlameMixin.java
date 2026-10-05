package aetherial.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;

import aetherial.registry.AeBlocks;

@Mixin(FireBlock.class)
public class FireBlockTamedFlameMixin {
    @ModifyArg(method = "checkBurnOut", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"), index = 1)
    private BlockState aetherial$burnWithoutPlacingFire(BlockState fire) {
        // A successful native burnout still consumes nearby fuel (and invokes onCaughtFire, including TNT).
        // Its lucky branch would replace that fuel with fire; tame fire leaves the spot empty instead.
        return (Object) this == AeBlocks.TAMED_FIRE.get() ? Blocks.AIR.defaultBlockState() : fire;
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/block/FireBlock;getIgniteOdds(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)I"))
    private int aetherial$preventAirSpread(int odds) {
        // The separate air loop never calls checkBurnOut, so retaining burnout alone would still spread fire.
        return (Object) this == AeBlocks.TAMED_FIRE.get() ? 0 : odds;
    }

    @Inject(method = "getStateWithAge", at = @At("RETURN"), cancellable = true)
    private void aetherial$preserveTamedState(LevelReader level, BlockPos pos, int age,
                                             CallbackInfoReturnable<BlockState> cir) {
        // Vanilla recomputes updates through static BaseFireBlock.getState, which otherwise replaces the
        // separate block with ordinary fire whenever a neighbor changes. Persist the tame identity.
        if ((Object) this == AeBlocks.TAMED_FIRE.get() && cir.getReturnValue().is(Blocks.FIRE)) {
            cir.setReturnValue(AeBlocks.TAMED_FIRE.get().withPropertiesOf(cir.getReturnValue()));
        }
    }
}
