package aetherial.ritual;

import aetherial.block.AltarBlockEntity;
import aetherial.registry.AeParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Common-safe bridge: server-synced work/outcomes, local particles, one shared item origin. */
public final class RitualParticles {
    private RitualParticles() {}

    public static void draw(Level level, BlockPos altar, AltarBlockEntity entity) {
        if (entity.item().isEmpty()) return;
        var showing = entity.showing();
        var ending = entity.ending();
        var plan = showing != null
            ? RitualChoreography.frame(showing.scene(), showing.motifs(), level.getGameTime() - showing.startedAt(),
                showing.timing().workTicks())
            : ending != null
                ? RitualChoreography.endingFrame(ending.showing().scene(), ending.showing().motifs(), ending.resolution(),
                    ending.showing().timing(), level.getGameTime() - ending.resolvedAt())
                : java.util.List.<RitualChoreography.Emission>of();
        double height = entity.presentation(level.getGameTime()).height();
        for (var emission : plan) {
            var p = emission.position();
            var v = emission.velocity();
            level.addParticle(options(emission), altar.getX() + .5 + p.x(), altar.getY() + height + p.y(),
                altar.getZ() + .5 + p.z(), v.x(), v.y(), v.z());
        }
    }

    public static void broken(ServerLevel level, BlockPos altar, double height) {
        // A removed block cannot tick its ending snapshot, so only this interruption needs a particle packet.
        for (var emission : RitualChoreography.finish(RitualScene.GLYPH_LOOM, RitualMotif.NONE,
                RitualChoreography.Resolution.INTERRUPTED)) {
            var p = emission.position();
            var v = emission.velocity();
            // Count zero preserves this planned velocity instead of spawning a random cloud.
            level.sendParticles(options(emission), altar.getX() + .5 + p.x(), altar.getY() + height + p.y(),
                altar.getZ() + .5 + p.z(), 0, v.x(), v.y(), v.z(), 1);
        }
    }

    public static void drawRune(Level level, BlockPos pos, aetherial.block.RuneInscriberBlockEntity entity) {
        var work = entity.showing();
        if (work == null || entity.item().isEmpty()) return;
        var ending = entity.ending();
        var plan = ending == null
            ? RitualChoreography.frame(RitualScene.RUNE_WEAVING, work.motif(),
                level.getGameTime() - work.startedAt(), work.timing().workTicks())
            : RitualChoreography.endingFrame(RitualScene.RUNE_WEAVING, work.motif(), ending.resolution(),
                work.timing(), level.getGameTime() - ending.resolvedAt());
        double height = entity.presentation(level.getGameTime()).height();
        for (var emission : plan) {
            var p = emission.position();
            var v = emission.velocity();
            level.addParticle(options(emission), pos.getX() + .5 + p.x(), pos.getY() + height + p.y(),
                pos.getZ() + .5 + p.z(), v.x(), v.y(), v.z());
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
            case CRIT -> ParticleTypes.CRIT;
            case HEART -> ParticleTypes.HEART;
            case COMPOSTER -> ParticleTypes.COMPOSTER;
            case SPLASH -> ParticleTypes.SPLASH;
            case NAUTILUS -> ParticleTypes.NAUTILUS;
            case ASH -> ParticleTypes.ASH;
        };
    }
}
