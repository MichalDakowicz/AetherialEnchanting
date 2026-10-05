package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

import aetherial.enchant.AeMountedFrostWalker;

@Mixin(LivingEntity.class)
public class LivingEntityMountedFrostWalkerMixin {
    @Inject(method = "onChangedBlock", at = @At("TAIL"))
    private void aetherial$freezeUnderRiddenHorse(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        AeMountedFrostWalker.onChangedBlock(level, (LivingEntity) (Object) this);
    }
}
