package aetherial.mixin;

import aetherial.enchant.AeAirborn;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayerAirbornMixin {
    @Shadow public ServerPlayer player;
    @Shadow private boolean clientIsFloating;

    // Vanilla's 80-tick floating budget is shorter than Airborn IV. Only a live, server-authorized hover
    // clears this flag; movement checks and fall-damage accounting in the packet handler still run.
    @Inject(method = "handleMovePlayer", at = @At("RETURN"))
    private void aetherial$authorizedHover(ServerboundMovePlayerPacket packet, CallbackInfo callback) {
        AeAirborn.afterTravel(this.player);
        if (AeAirborn.hovering(this.player)) this.clientIsFloating = false;
    }
}
