package aetherial.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import aetherial.AetherialEnchanting;
import aetherial.enchant.AeMagnet;

/** Only requests a toggle; the server checks worn leggings and owns the saved state. */
public record MagnetTogglePayload() implements CustomPacketPayload {
    public static final MagnetTogglePayload INSTANCE = new MagnetTogglePayload();
    public static final Type<MagnetTogglePayload> TYPE = new Type<>(AetherialEnchanting.id("magnet_toggle"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MagnetTogglePayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<MagnetTogglePayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                AeMagnet.toggle(player);
            }
        }));
    }
}
