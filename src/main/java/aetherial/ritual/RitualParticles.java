package aetherial.ritual;

import aetherial.block.AltarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;

/** Client tick presentation uses the server's commit snapshot rather than scanning a partially loaded room. */
public final class RitualParticles {
    private static final DustParticleOptions GLYPH = new DustParticleOptions(0xB38EF3, .55F);
    private static final DustParticleOptions WARD = new DustParticleOptions(0xD3DBFF, .6F);

    private RitualParticles() {}

    public static void draw(Level level, BlockPos altar, AltarBlockEntity.Showing showing) {
        long elapsed = level.getGameTime() - showing.startedAt();
        if (elapsed < 0 || elapsed > showing.kind().durationTicks() || elapsed % 3 != 0) return;
        double progress = showing.kind().progress(elapsed);
        double x = altar.getX() + .5;
        double y = altar.getY() + 1.55;
        double z = altar.getZ() + .5;
        var dust = showing.scene() == RitualScene.WARDED_SEVERANCE ? WARD : GLYPH;
        for (var point : RitualChoreography.frame(showing.scene(), progress, elapsed)) {
            level.addParticle(dust, x + point.x(), y + point.y(), z + point.z(), 0, 0, 0);
        }
        int lane = 0;
        for (BlockPos source : showing.sources()) {
            var start = new RitualChoreography.Point(source.getX() + .5, source.getY() + .8, source.getZ() + .5);
            var target = new RitualChoreography.Point(x, y, z);
            var point = RitualChoreography.strand(start, target, (elapsed % 20) / 20.0,
                showing.scene().outward(), lane++);
            level.addParticle(dust, point.x(), point.y(), point.z(), 0, 0, 0);
        }
        if (showing.motif() == RitualMotif.FORGE || showing.scene() == RitualScene.BORROWED_CROWN) {
            double angle = elapsed * .18;
            level.addParticle(ParticleTypes.SMALL_FLAME, x + Math.cos(angle) * .5, y - .4,
                z + Math.sin(angle) * .5, 0, .025, 0);
        } else if (showing.motif() == RitualMotif.SURGE && elapsed % 12 < 4) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y + .2, z, .02, 0, .02);
        } else if (showing.motif() == RitualMotif.WINGS) {
            for (int side : new int[]{-1, 1}) {
                level.addParticle(ParticleTypes.END_ROD, x + side * .8, y + .25, z, 0, .005, 0);
            }
        }
    }
}
