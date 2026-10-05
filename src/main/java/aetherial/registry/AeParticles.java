package aetherial.registry;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import aetherial.AetherialEnchanting;

/** Typed colors use vanilla codecs, so normal particle packets and commands remain compatible. */
public final class AeParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
        DeferredRegister.create(Registries.PARTICLE_TYPE, AetherialEnchanting.MOD_ID);
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> RITUAL_SPARK =
        PARTICLES.register("ritual_spark", AeParticles::colored);
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> RITUAL_GLYPH =
        PARTICLES.register("ritual_glyph", AeParticles::colored);

    private AeParticles() {}

    private static ParticleType<ColorParticleOption> colored() {
        return new ParticleType<>(false) {
            @Override
            public MapCodec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                return ColorParticleOption.streamCodec(this);
            }
        };
    }
}
