package aetherial.mixin;

import aetherial.enchant.AeLightningStrike;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightningBolt.class)
public class LightningBoltCasterFireMixin {
    @Redirect(method = "spawnFire", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/block/state/BlockState;canSurvive(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean aetherial$avoidCasterCell(BlockState fire, LevelReader level, BlockPos pos) {
        return !AeLightningStrike.protectsFireCell((LightningBolt) (Object) this, pos) && fire.canSurvive(level, pos);
    }
}
