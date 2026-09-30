package aetherial.mixin;

import aetherial.enchant.AeRocketeer;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayerRocketeerMixin {
    @Shadow public ServerPlayer player;

    // Run after vanilla's main-thread check but before replacing its previous input. Other changed keys
    // and duplicate held-jump packets must not consume another rocket. Input arrives before move packets.
    @Inject(method = "handlePlayerInput", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/server/level/ServerPlayer;setLastClientInput(Lnet/minecraft/world/entity/player/Input;)V"))
    private void aetherial$jumpRocket(ServerboundPlayerInputPacket packet, CallbackInfo callback) {
        if (((ServerGamePacketListenerImpl) (Object) this).hasClientLoaded()) {
            AeRocketeer.onInput(this.player, this.player.getLastClientInput().jump(), packet.input().jump());
        }
    }
}
