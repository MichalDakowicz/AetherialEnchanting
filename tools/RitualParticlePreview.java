import java.util.Locale;
import aetherial.ritual.RitualChoreography;
import aetherial.ritual.RitualMotif;
import aetherial.ritual.RitualScene;
import aetherial.ritual.RitualPresentation;
import aetherial.ritual.RitualTiming;

/** Dump the actual game-free emission planner; the preview never maintains a second choreography. */
public final class RitualParticlePreview {
    public static void main(String[] args) {
        Locale.setDefault(Locale.ROOT);
        System.out.print("[");
        String[] scenes = {"GLYPH_LOOM", "LIVING_FOLIO", "UNBINDING_THREAD", "BORROWED_CROWN", "CROWN_SUNDERING",
            "WARDED_SEVERANCE", "STITCHWORK", "SEALED_CONSTELLATION", "GLYPH_LOOM", "GLYPH_LOOM", "GLYPH_LOOM",
            "GLYPH_LOOM", "GLYPH_LOOM", "GLYPH_LOOM", "GLYPH_LOOM", "GLYPH_LOOM"};
        RitualTiming[] timings = {RitualTiming.STANDARD, RitualTiming.STANDARD, RitualTiming.STANDARD,
            RitualTiming.OVER_LEVEL, RitualTiming.OVER_LEVEL, RitualTiming.STANDARD, RitualTiming.UTILITY,
            RitualTiming.STANDARD, RitualTiming.AETHERIAL, RitualTiming.AETHERIAL, RitualTiming.CORE,
            RitualTiming.CORE, RitualTiming.CORE, RitualTiming.CORE, RitualTiming.STANDARD, RitualTiming.AETHERIAL};
        RitualMotif[] motifs = {RitualMotif.FORGE, RitualMotif.SURGE, RitualMotif.WINGS, RitualMotif.STILLNESS,
            RitualMotif.SOUL, RitualMotif.VERDANT, RitualMotif.FROST, RitualMotif.ECHO};
        for (int i = 0; i < scenes.length; i++) {
            if (i > 0) System.out.print(",");
            var scene = RitualScene.valueOf(scenes[i]);
            var motif = i >= 8 ? motifs[i - 8] : RitualMotif.NONE;
            var timing = timings[i];
            int duration = timing.workTicks();
            int end = timing.totalTicks() + 12;
            System.out.printf("{\"scene\":\"%s\",\"motif\":\"%s\",\"timing\":\"%s\",\"duration\":%d,\"frames\":[",
                scene, motif, timing, duration);
            for (int tick = 0; tick <= end; tick++) {
                if (tick > 0) System.out.print(",");
                var emissions = tick >= duration
                    ? RitualChoreography.endingFrame(scene, motif, RitualChoreography.Resolution.SUCCESS, timing, tick - duration)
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
                        RitualPresentation.workSpin(duration, duration), timing);
                System.out.printf("[%.6f,%.6f]", pose.height(), tick * .04 + pose.rotationOffset());
            }
            System.out.printf("],\"infusion\":%d,\"seal\":%d,\"return\":%d}",
                timing.infusionTicks(), timing.sealTicks(), timing.returnTicks());
        }
        System.out.println("]");
    }
}
