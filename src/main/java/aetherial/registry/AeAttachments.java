package aetherial.registry;

import java.util.function.Supplier;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import aetherial.AetherialEnchanting;
import aetherial.essence.Essence;

/**
 * State that belongs to a player rather than to any item or block.
 *
 * <p>Distinct from {@link AeDataComponents}, which is state one item stack carries, and from
 * {@link AeDataRegistries}, which is a rule that applies to all of them. This is the third kind: something the
 * <i>person</i> owns and carries between worlds' worth of altars.
 */
public final class AeAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, AetherialEnchanting.MOD_ID);

    /**
     * <b>26.2 note:</b> {@code AttachmentType.Builder.serialize} takes a {@link MapCodec}, not a {@code Codec}.
     * Every 1.21-era example passes a plain {@code Codec} and no longer compiles. Kept here rather than on
     * {@link Essence} for the reason that record's javadoc gives: the unit tests run without
     * {@code com.mojang.serialization} on the classpath, so a codec field there would make the arithmetic
     * untestable.
     *
     * <p>Non-negative rather than merely an int, so a save edited by hand is rejected at load with a message
     * rather than silently clamped somewhere further along.
     */
    private static final MapCodec<Essence> ESSENCE_CODEC = RecordCodecBuilder.mapCodec(
        i -> i.group(ExtraCodecs.NON_NEGATIVE_INT.fieldOf("amount").forGetter(Essence::amount))
            .apply(i, Essence::new)
    );

    /** One var-int. Typed on {@link ByteBuf} rather than the registry-aware buffer, because the field needs neither. */
    private static final StreamCodec<ByteBuf, Essence> ESSENCE_STREAM_CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, Essence::amount, Essence::new);

    /**
     * Section 10 — the player's essence bank.
     *
     * <p><b>On the player, not on the altar</b>, and that is section 10's own resolution rather than an
     * implementation preference. Essence is collectable from world one and the altar's GUI is only where it is
     * <i>viewed and spent</i>; a pool an altar held could not be banked before the first altar existed, and
     * could be lost to one that was broken, griefed or forgotten. See {@code AeEssence} for the reading half.
     *
     * <p><b>{@code copyOnDeath} because a creeper is not a tax.</b> Essence is banked labour, and section 10
     * puts it in the same class of thing as a skill rather than as cargo — it cannot be piped, shared or
     * automated, so losing it on death would be losing something the player cannot rebuild by any route except
     * doing the work again. It is also the same argument the section already accepts for griefing.
     *
     * <p><b>Synced only to its owner</b>, which is the part worth reading twice. The one-argument
     * {@code sync(StreamCodec)} sends to every client that receives the holding object, and for a player
     * attachment that means every other player who has your entity in view — so the plain overload would
     * broadcast one player's private balance across the server for nothing. The predicate overload narrows it
     * to the holder themselves. {@code setData} then re-syncs on every write with no payload, handler or
     * cadence of this mod's own, which is why the altar's essence figure is live where its structure survey is
     * a snapshot.
     */
    public static final Supplier<AttachmentType<Essence>> ESSENCE = ATTACHMENTS.register(
        "essence",
        () -> AttachmentType.builder(() -> Essence.EMPTY)
            // serialize before copyOnDeath, and not for tidiness: copyOnDeath throws outright if no serializer
            // has been set yet, so the chain only works in this order.
            .serialize(ESSENCE_CODEC)
            .copyOnDeath()
            .sync((holder, to) -> holder == to, ESSENCE_STREAM_CODEC)
            .build());

    private AeAttachments() {}

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}
