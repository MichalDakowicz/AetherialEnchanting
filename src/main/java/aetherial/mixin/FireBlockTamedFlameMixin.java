package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;

import aetherial.registry.AeBlocks;

@Mixin(FireBlock.class)
public class FireBlockTamedFlameMixin {
    @Inject(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/block/FireBlock;checkBurnOut(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;ILnet/minecraft/util/RandomSource;ILnet/minecraft/core/Direction;)V", ordinal = 0), cancellable = true)
    private void aetherial$skipNeighborBurning(BlockState state, ServerLevel level, BlockPos pos,
                                               RandomSource random, CallbackInfo ci) {
        // Native rain, support checks and aging run first. Cancelling at tick HEAD would accidentally turn
        // a safe flame into an eternal flame; cancelling individual neighbor calls would leave air spread.
        if ((Object) this == AeBlocks.TAMED_FIRE.get()) ci.cancel();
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
