package aetherial.mixin;

import aetherial.enchant.AeEmberwalk;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BaseFireBlock.class)
public class BaseFireBlockEmberwalkMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void aetherial$safeFireAtFeet(BlockState state, Level level, BlockPos pos, Entity entity,
            InsideBlockEffectApplier effects, boolean precise, CallbackInfo ci) {
        if (AeEmberwalk.safeContact(level, pos, entity)) {
            effects.apply(InsideBlockEffectType.CLEAR_FREEZE);
            ci.cancel();
        }
    }
}
