package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import aetherial.enchant.AeLightfoot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(SculkSensorBlock.class)
public class SculkSensorLightfootMixin {
    @Inject(method = "stepOn", at = @At("HEAD"), cancellable = true)
    private void aetherial$ignoreDirectLightfootStep(Level level, BlockPos pos, BlockState state,
                                                       Entity entity, CallbackInfo ci) {
        // A sensor stepped on directly bypasses handleGameEvent and force-schedules its own vibration.
        // Block.stepOn is empty in 26.2, so skipping this override removes only that direct shortcut.
        if (AeLightfoot.isWearing(entity)) {
            ci.cancel();
        }
    }
}
