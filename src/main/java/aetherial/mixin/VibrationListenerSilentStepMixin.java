package aetherial.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;

import aetherial.enchant.AeSilentStep;

@Mixin(VibrationSystem.Listener.class)
public class VibrationListenerSilentStepMixin {
    @Shadow @Final private VibrationSystem system;

    @Inject(method = "handleGameEvent", at = @At("HEAD"), cancellable = true)
    private void aetherial$shortenSilentStepHearing(ServerLevel level, Holder<GameEvent> event,
                                                    GameEvent.Context context, Vec3 sourcePosition,
                                                    CallbackInfoReturnable<Boolean> cir) {
        if (AeSilentStep.beyondHearingRange(this.system, level, context, sourcePosition)) {
            cir.setReturnValue(false);
        }
    }
}
