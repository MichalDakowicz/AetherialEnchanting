import java.util.Locale;
import aetherial.ritual.RitualChoreography;
import aetherial.ritual.RitualMotif;
import aetherial.ritual.RitualScene;
import aetherial.ritual.RitualPresentation;

/** Dump the actual game-free emission planner; the preview never maintains a second choreography. */
public final class RitualParticlePreview {
    public static void main(String[] args) {
        Locale.setDefault(Locale.ROOT);
        System.out.print("[");
        String[] scenes = {"GLYPH_LOOM", "LIVING_FOLIO", "UNBINDING_THREAD", "BORROWED_CROWN", "CROWN_SUNDERING",
            "WARDED_SEVERANCE", "STITCHWORK", "SEALED_CONSTELLATION", "GLYPH_LOOM", "GLYPH_LOOM", "GLYPH_LOOM",
            "GLYPH_LOOM", "GLYPH_LOOM", "GLYPH_LOOM", "GLYPH_LOOM", "GLYPH_LOOM"};
        int[] durations = {80, 80, 60, 80, 100, 100, 60, 40, 80, 80, 80, 80, 80, 80, 80, 80};
        RitualMotif[] motifs = {RitualMotif.FORGE, RitualMotif.SURGE, RitualMotif.WINGS, RitualMotif.STILLNESS,
            RitualMotif.SOUL, RitualMotif.VERDANT, RitualMotif.FROST, RitualMotif.ECHO};
        for (int i = 0; i < scenes.length; i++) {
            if (i > 0) System.out.print(",");
            var scene = RitualScene.valueOf(scenes[i]);
            var motif = i >= 8 ? motifs[i - 8] : RitualMotif.NONE;
            int duration = durations[i];
            int end = duration + RitualPresentation.ENDING_TICKS + 12;
            System.out.printf("{\"scene\":\"%s\",\"motif\":\"%s\",\"duration\":%d,\"frames\":[", scene, motif, duration);
            for (int tick = 0; tick <= end; tick++) {
                if (tick > 0) System.out.print(",");
                var emissions = tick >= duration
                    ? RitualChoreography.endingFrame(scene, motif, RitualChoreography.Resolution.SUCCESS, tick - duration)
                    : RitualChoreography.frame(scene, motif, tick, duration);
                System.out.print("[");
                for (int j = 0; j < emissions.size(); j++) {
                    if (j > 0) System.out.print(",");
                    var e = emissions.get(j);
                    System.out.printf("[\"%s\",%d,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f]", e.brush(), e.color(),
                        e.position().x(), e.position().y(), e.position().z(), e.velocity().x(), e.velocity().y(), e.velocity().z());
                }
                System.out.print("]");
            }
            System.out.print("],\"poses\":[");
            for (int tick = 0; tick <= end; tick++) {
                if (tick > 0) System.out.print(",");
                var pose = tick < duration
                    ? RitualPresentation.work(tick, tick, duration, 0, 0)
                    : RitualPresentation.ending(tick, tick - duration, duration, duration, 0, true,
                        RitualPresentation.workSpin(duration, duration));
                System.out.printf("[%.6f,%.6f]", pose.height(), tick * .04 + pose.rotationOffset());
            }
            System.out.printf("],\"infusion\":%d,\"seal\":%d,\"return\":%d}",
                RitualPresentation.INFUSION_TICKS, RitualPresentation.SEAL_TICKS, RitualPresentation.RETURN_TICKS);
        }
        System.out.println("]");
    }
}
