package aetherial.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import aetherial.AetherialEnchanting;
import aetherial.integrity.Integrity;

/**
 * The mod's item data components.
 *
 * <p>Distinct from {@link AeDataRegistries}: a data component is state carried by one item stack, where a
 * datapack registry is a rule that applies to all of them. Integrity is per-item by necessity — two swords with
 * the same enchantments have separate pools.
 */
public final class AeDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AetherialEnchanting.MOD_ID);

    /**
     * The codecs live here rather than on {@link Integrity} because that record has to stay loadable without
     * the game on the classpath — the unit tests run without it, and a {@code Codec} field would drag in
     * {@code com.mojang.serialization} at class initialisation. This class is the only consumer anyway.
     *
     * <p>{@code max} is positive rather than merely non-negative: a stack carrying a pool of zero is a pool
     * nothing can ever be put into, which is not a state the altar can produce and not one worth loading.
     */
    private static final Codec<Integrity> INTEGRITY_CODEC = RecordCodecBuilder.create(
        i -> i.group(
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("current").forGetter(Integrity::current),
                ExtraCodecs.POSITIVE_INT.fieldOf("max").forGetter(Integrity::max)
            )
            .apply(i, Integrity::new)
    );

    /** Two var-ints. Typed on {@link ByteBuf} rather than the registry-aware buffer, because neither field needs one. */
    private static final StreamCodec<ByteBuf, Integrity> INTEGRITY_STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, Integrity::current,
        ByteBufCodecs.VAR_INT, Integrity::max,
        Integrity::new
    );

    /**
     * Section 8 — the second pool, spent by backlash and refilled only at the altar.
     *
     * <p><b>Network-synchronised, and that is not optional here.</b> The bar under the durability bar and the
     * figure on the tooltip are both drawn client-side every frame an inventory is open; a client that had to
     * ask the server would draw a blank bar on the frame that matters, and a client that guessed would tell the
     * player an item is safer than it is.
     *
     * <p><b>Absence is meaningful.</b> An item with no component has no pool at all, which is what every
     * ordinary item in the world is — not a full pool, and not an empty one. Anything reading integrity has to
     * distinguish those three, so nothing here supplies a default value; see {@code AeIntegrity}.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integrity>> INTEGRITY =
        DATA_COMPONENTS.registerComponentType("integrity", builder -> builder
            .persistent(INTEGRITY_CODEC)
            .networkSynchronized(INTEGRITY_STREAM_CODEC));

    private AeDataComponents() {}
}
