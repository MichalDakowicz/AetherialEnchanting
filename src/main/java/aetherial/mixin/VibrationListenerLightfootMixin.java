package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import aetherial.enchant.AeLightfoot;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;

@Mixin(VibrationSystem.Listener.class)
public class VibrationListenerLightfootMixin {
    @Shadow @Final private VibrationSystem system;

    @Inject(method = "handleGameEvent", at = @At("HEAD"), cancellable = true)
    private void aetherial$ignoreLightfootMovement(ServerLevel level, Holder<GameEvent> event,
                                                    GameEvent.Context context, Vec3 sourcePosition,
                                                    CallbackInfoReturnable<Boolean> cir) {
        // dampensVibrations would also hide placing, breaking, and using items. Filtering every listener
        // would alter Warden behavior too, so only sculk sensors lose this wearer's movement events.
        if (this.system instanceof SculkSensorBlockEntity
                && AeLightfoot.silencesMovement(context.sourceEntity(), event)) {
            cir.setReturnValue(false);
        }
    }
}
