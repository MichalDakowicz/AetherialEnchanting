package aetherial.ritual;

import aetherial.block.AltarBlockEntity;
import aetherial.registry.AeParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Common-safe bridge: local client work, server-reported conclusions, no room-wide particle tethers. */
public final class RitualParticles {
    private RitualParticles() {}

    public static void draw(Level level, BlockPos altar, AltarBlockEntity.Showing showing) {
        long elapsed = level.getGameTime() - showing.startedAt();
        for (var emission : RitualChoreography.frame(showing.scene(), showing.motif(), elapsed, showing.kind().durationTicks())) {
            var p = emission.position();
            var v = emission.velocity();
            level.addParticle(options(emission), altar.getX() + .5 + p.x(), altar.getY() + 1.55 + p.y(),
                altar.getZ() + .5 + p.z(), v.x(), v.y(), v.z());
        }
    }

    public static void finish(ServerLevel level, BlockPos altar, RitualScene scene, RitualMotif motif,
                              RitualChoreography.Resolution resolution) {
        for (var emission : RitualChoreography.finish(scene, motif, resolution)) {
            var p = emission.position();
            var v = emission.velocity();
            // Count zero preserves this planned velocity instead of spawning a random cloud.
            level.sendParticles(options(emission), altar.getX() + .5 + p.x(), altar.getY() + 1.55 + p.y(),
                altar.getZ() + .5 + p.z(), 0, v.x(), v.y(), v.z(), 1);
        }
    }

    private static ParticleOptions options(RitualChoreography.Emission emission) {
        return switch (emission.brush()) {
            case SPARK -> ColorParticleOption.create(AeParticles.RITUAL_SPARK.get(), 0xFF000000 | emission.color());
            case GLYPH -> ColorParticleOption.create(AeParticles.RITUAL_GLYPH.get(), 0xFF000000 | emission.color());
            case ENCHANT -> ParticleTypes.ENCHANT;
            case FLAME -> ParticleTypes.SMALL_FLAME;
            case SOUL_FIRE -> ParticleTypes.SOUL_FIRE_FLAME;
            case SOUL -> ParticleTypes.SCULK_SOUL;
            case SMOKE -> ParticleTypes.SMOKE;
            case ELECTRIC -> ParticleTypes.ELECTRIC_SPARK;
            case SCULK_POP -> ParticleTypes.SCULK_CHARGE_POP;
            case WAX -> ParticleTypes.WAX_ON;
            case SCRAPE -> ParticleTypes.SCRAPE;
            case SNOW -> ParticleTypes.SNOWFLAKE;
            case SPORE -> ParticleTypes.SPORE_BLOSSOM_AIR;
        };
    }
}
