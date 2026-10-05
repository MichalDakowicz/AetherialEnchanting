package aetherial.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import aetherial.AetherialEnchanting;

/** Immutable miner-only visual snapshot; it neither replaces nor edits world blocks. */
public record ProspectorRevealPayload(Identifier dimension, List<Outline> outlines, long until)
        implements CustomPacketPayload {
    public record Outline(BlockPos position, int color) {
        public Outline {
            position = position.immutable();
            color |= 0xFF000000;
        }
    }

    public static final Type<ProspectorRevealPayload> TYPE = new Type<>(AetherialEnchanting.id("prospector_reveal"));
    private static final int MAX_POSITIONS = 4096;
    public static final StreamCodec<RegistryFriendlyByteBuf, ProspectorRevealPayload> CODEC = new StreamCodec<>() {
        @Override
        public ProspectorRevealPayload decode(RegistryFriendlyByteBuf buffer) {
            Identifier dimension = Identifier.STREAM_CODEC.decode(buffer);
            long until = buffer.readLong();
            int count = ByteBufCodecs.VAR_INT.decode(buffer);
            if (count < 0 || count > MAX_POSITIONS) throw new IllegalArgumentException("Oversized ore reveal");
            List<Outline> outlines = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                outlines.add(new Outline(BlockPos.STREAM_CODEC.decode(buffer), buffer.readInt()));
            }
            return new ProspectorRevealPayload(dimension, outlines, until);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buffer, ProspectorRevealPayload value) {
            Identifier.STREAM_CODEC.encode(buffer, value.dimension);
            buffer.writeLong(value.until);
            ByteBufCodecs.VAR_INT.encode(buffer, value.outlines.size());
            for (Outline outline : value.outlines) {
                BlockPos.STREAM_CODEC.encode(buffer, outline.position);
                buffer.writeInt(outline.color);
            }
        }
    };

    public ProspectorRevealPayload {
        outlines = List.copyOf(outlines);
        if (outlines.size() > MAX_POSITIONS) throw new IllegalArgumentException("Oversized ore reveal");
    }

    public List<BlockPos> positions() {
        return outlines.stream().map(Outline::position).toList();
    }

    @Override
    public Type<ProspectorRevealPayload> type() { return TYPE; }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToClient(TYPE, CODEC);
    }
}
