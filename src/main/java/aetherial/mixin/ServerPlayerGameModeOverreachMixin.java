package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import aetherial.enchant.AeOverreach;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeOverreachMixin {
    @Shadow @Final protected ServerPlayer player;

    @Inject(method = "removeBlock", at = @At("RETURN"))
    private void aetherial$breakBehindSuccessfulCut(BlockPos pos, BlockState state, boolean harvest, ItemStack tool,
                                                    CallbackInfoReturnable<Boolean> result) {
        // destroyBlock returns true even when a block's removal hook refuses. removeBlock reports actual
        // removal, after the original tool wear and before drops use their preserved tool snapshot.
        AeOverreach.afterBreak(this.player, pos, result.getReturnValue());
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void aetherial$forgetDeniedCut(BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValue()) AeOverreach.afterBreak(this.player, pos, false);
    }
}
