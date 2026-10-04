package aetherial.ritual;

import java.util.ArrayList;
import java.util.List;

/** Local emission plans: world state and transaction decisions never enter this class. */
public final class RitualChoreography {
    public static final int MAX_PER_TICK = 96;
    public static final double REACH = 1.8;
    public enum Brush { SPARK, GLYPH, ENCHANT, FLAME, SOUL_FIRE, SOUL, SMOKE, ELECTRIC, SCULK_POP,
        WAX, SCRAPE, SNOW, SPORE, CRIT, HEART, COMPOSTER, SPLASH, NAUTILUS, ASH }
    public enum Resolution { SUCCESS, FAILURE, LOCKED, INTERRUPTED }
    public enum Phase { IGNITION, WORK, GATHERING }
    public record Point(double x, double y, double z) {}
    public record Emission(Brush brush, Point position, Point velocity, int color) {}
    private static final int GOLD = 0xFFF0BA;
    private static final int BLUE = 0x86CDFF;
    private static final int WARD = 0x74F5DA;
    private static final int HEAT = 0xFFC15C;

    private RitualChoreography() {}

    public static Phase phase(double progress) {
        return progress < .18 ? Phase.IGNITION : progress < .78 ? Phase.WORK : Phase.GATHERING;
    }

    public static int color(RitualScene scene) {
        return switch (scene) {
            case BORROWED_CROWN, CROWN_SUNDERING -> HEAT;
            case WARDED_SEVERANCE -> WARD;
            case LIVING_FOLIO, UNBINDING_THREAD -> BLUE;
            default -> GOLD;
        };
    }

    public static List<Emission> frame(RitualScene scene, RitualMotif motif, long actualElapsed, int duration) {
        if (actualElapsed < 0 || actualElapsed >= duration || duration <= 0) return List.of();
        double p = (double) actualElapsed / duration;
        // Stretch the choreography with its tier, rather than replaying the same short loop more often.
        long elapsed = Math.round(actualElapsed * 80.0 / duration);
        double spin = elapsed * .11;
        List<Emission> out = new ArrayList<>();
        // Short overlapping fades keep the opening seal continuous instead of blinking on spaced ticks.
        int tint = motif == RitualMotif.NONE ? color(scene) : motif.color();
        if (p < .23) ring(out, 24, 1.25 - .35 * p / .23, -.85, spin * .25, tint, 0);
        double gather = Math.clamp((p - .78) / .22, 0, 1);
        double radius = .85 * (1 - gather * .7);
        switch (scene) {
            case RUNE_WEAVING -> {
                var orbit = RunePresentation.orbit(actualElapsed, -1, RitualTiming.CORE, false);
                for (int step = 0; step < 16; step++) {
                    double a = step * Math.PI / 8 - spin * .35;
                    emit(out, Brush.SPARK, Math.cos(a) * radius, -.7, Math.sin(a) * radius,
                        -Math.sin(a) * .012, .008, Math.cos(a) * .012, tint);
                }
                for (int step = 0; step < 8; step++) {
                    double t = step / 8.0;
                    emit(out, Brush.SPARK, orbit.x() * (1 - t), orbit.y() * (1 - t) + Math.sin(t * Math.PI) * .25,
                        orbit.z() * (1 - t), -orbit.x() * .025, 0, -orbit.z() * .025, tint);
                }
                if (actualElapsed % 3 == 0) {
                    emit(out, Brush.GLYPH, orbit.x(), orbit.y(), orbit.z(), 0, .012, 0, tint);
                }
            }
            case GLYPH_LOOM -> {
                for (int arm = 0; arm < 3; arm++) {
                    for (int step = 0; step < 6; step++) {
                        double a = spin + arm * Math.PI * 2 / 3 - step * .16;
                        double y = -.45 + ((elapsed + arm * 9 + step) % 28) / 28.0;
                        emit(out, Brush.SPARK, radius * Math.cos(a), y, radius * Math.sin(a),
                            -Math.sin(a) * .025, .012, Math.cos(a) * .025, arm == 1 ? BLUE : GOLD);
                    }
                }
                glyphs(out, elapsed, radius, GOLD);
            }
            case LIVING_FOLIO -> {
                for (int page = -1; page <= 1; page += 2) {
                    for (int step = 0; step < 10; step++) {
                        double t = step / 9.0;
                        double a = spin * .5 + page * t * Math.PI * 1.5;
                        emit(out, Brush.SPARK, Math.cos(a) * radius, (t - .5) * 1.1,
                            Math.sin(a) * radius, -Math.sin(a) * .018, .008, Math.cos(a) * .018, page < 0 ? GOLD : BLUE);
                    }
                }
                glyphs(out, elapsed, radius * .8, BLUE);
            }
            case UNBINDING_THREAD, CROWN_SUNDERING -> {
                for (int lane = 0; lane < 4; lane++) {
                    double travel = ((elapsed + lane * 7) % 30) / 30.0;
                    double a = lane * Math.PI / 2 + spin * .25;
                    double r = .18 + travel * 1.2;
                    for (int tail = 0; tail < 4; tail++) {
                        double rt = r - tail * .07;
                        emit(out, Brush.SPARK, Math.cos(a) * rt, .15 + travel * .45,
                            Math.sin(a) * rt, Math.cos(a) * .028, .008, Math.sin(a) * .028, color(scene));
                    }
                    if (elapsed % 5 == lane) emit(out, Brush.GLYPH, Math.cos(a) * r, .2 + travel * .45,
                        Math.sin(a) * r, Math.cos(a) * .022, .005, Math.sin(a) * .022, color(scene));
                }
                if (scene == RitualScene.CROWN_SUNDERING && elapsed % 3 == 0) {
                    ring(out, 12, .55 + p * .55, .6 + p * .15, spin, HEAT, .018);
                    emit(out, Brush.FLAME, 0, -.4, 0, 0, .035, 0, HEAT);
                }
            }
            case BORROWED_CROWN -> {
                ring(out, 18, radius, .6, -spin * .5, HEAT, -.01);
                for (int jet = 0; jet < 6; jet++) {
                    double a = jet * Math.PI / 3 + spin * .15;
                    double r = .65 * (1 - gather * .5);
                    for (int step = 0; step < 3; step++) {
                        double y = -.55 + ((elapsed + jet * 3 + step * 3) % 24) / 24.0;
                        emit(out, Brush.SPARK, Math.cos(a) * r, y, Math.sin(a) * r, 0, .025, 0, HEAT);
                    }
                    if (elapsed % 3 == 0) emit(out, Brush.FLAME, Math.cos(a) * r, -.65,
                        Math.sin(a) * r, 0, .045, 0, HEAT);
                }
            }
            case WARDED_SEVERANCE -> {
                for (int plane = 0; plane < 3; plane++) {
                    for (int step = 0; step < 12; step++) {
                        double a = step * Math.PI / 6 + spin * (plane % 2 == 0 ? 1 : -1);
                        double u = Math.cos(a) * radius, v = Math.sin(a) * radius;
                        emit(out, Brush.SPARK, plane == 0 ? u : plane == 1 ? 0 : v,
                            plane == 0 ? 0 : u, plane == 1 ? v : plane == 0 ? v : 0, 0, .003, 0, WARD);
                    }
                }
                if (elapsed % 4 == 0) {
                    emit(out, Brush.SOUL, .1 * Math.cos(spin), 0, .1 * Math.sin(spin), 0, .015, 0, WARD);
                    emit(out, Brush.SMOKE, 0, -.1, 0, 0, .015, 0, 0x384455);
                }
                if (elapsed % 12 == 0) emit(out, Brush.SCULK_POP, 0, .25, 0, 0, .01, 0, WARD);
                if (elapsed % 8 == 0) emit(out, Brush.SOUL_FIRE, 0, -.5, 0, 0, .02, 0, WARD);
            }
            case STITCHWORK -> {
                int seam = Math.min(4, (int) (p * 5));
                double sweep = (elapsed % 16) / 15.0;
                for (int i = 0; i < 14; i++) {
                    double t = Math.clamp(sweep - i * .035, 0, 1);
                    emit(out, Brush.SPARK, (t - .5) * 1.2, -.35 + seam * .16,
                        Math.sin(t * Math.PI * 4) * .12, .015, .003, 0, GOLD);
                }
                if (elapsed % 3 == 0) emit(out, Brush.SCRAPE, (sweep - .5) * 1.2, -.35 + seam * .16, 0, 0, .02, 0, GOLD);
                ring(out, 8, radius, -.55, -spin, BLUE, 0);
            }
            case SEALED_CONSTELLATION -> {
                for (int star = 0; star < 5; star++) {
                    double a = star * Math.PI * 2 / 5 + spin * .35;
                    for (int tail = 0; tail < 4; tail++) {
                        double at = a - tail * .045;
                        emit(out, Brush.SPARK, Math.cos(at) * radius, Math.sin(at * 2) * .4,
                            Math.sin(at) * radius, -Math.sin(a) * .02, 0, Math.cos(a) * .02, GOLD);
                    }
                    if (elapsed % 8 == star) emit(out, Brush.GLYPH, Math.cos(a) * radius,
                        Math.sin(a * 2) * .4, Math.sin(a) * radius, 0, .006, 0, GOLD);
                }
                if (elapsed % 2 == 0) emit(out, Brush.ENCHANT, 0, -.1, 0,
                    Math.cos(spin) * .7, .8, Math.sin(spin) * .7, GOLD);
            }
        }
        if (motif != RitualMotif.NONE) {
            // The task remains legible underneath the power; equal-strength generic braids hid its identity.
            List<Emission> support = new ArrayList<>();
            for (int i = 0; i < out.size(); i += 2) {
                var e = out.get(i);
                if (e.brush() != Brush.SPARK && e.brush() != Brush.GLYPH) continue;
                support.add(new Emission(e.brush(), e.position(), e.velocity(), muted(tint)));
            }
            out = support;
            if (p > .12) out.addAll(EnchantmentEffects.frame(motif, elapsed));
        }
        // Gathering focuses the working space; only the synced server outcome starts successful infusion.
        if (gather > 0) {
            double scale = 1 - gather * .45;
            out.replaceAll(e -> new Emission(e.brush(),
                new Point(e.position().x() * scale, e.position().y() * scale, e.position().z() * scale),
                new Point(e.velocity().x() * (1 - gather), e.velocity().y() * (1 - gather),
                    e.velocity().z() * (1 - gather)), e.color()));
            ring(out, 16, .85 * (1 - gather) + .18, .35 * (1 - gather), spin, tint, -.015);
        }
        if (out.size() > MAX_PER_TICK) throw new IllegalStateException("ritual emission budget exceeded");
        return List.copyOf(out);
    }

    public static List<Emission> finish(RitualScene scene, RitualMotif motif, Resolution result) {
        return endingFrame(scene, motif, result, RitualTiming.STANDARD, 0);
    }

    public static List<Emission> frame(RitualScene scene, List<RitualMotif> motifs, long elapsed, int duration) {
        return frame(scene, RitualMotif.active(motifs, duration > 0 ? elapsed / (double) duration : 0), elapsed, duration);
    }

    public static List<Emission> endingFrame(RitualScene scene, List<RitualMotif> motifs, Resolution result,
                                            RitualTiming timing, long elapsed) {
        double p = Math.clamp(elapsed / (double) timing.infusionTicks(), 0, 1);
        // Cycle the same committed powers during infusion, then retain the final signature for descent.
        return endingFrame(scene, RitualMotif.active(motifs, .18 + p * .60), result, timing, elapsed);
    }

    public static List<Emission> endingFrame(RitualScene scene, RitualMotif motif, Resolution result,
                                            RitualTiming timing, long elapsed) {
        if (elapsed < 0 || elapsed >= timing.endingTicks()) return List.of();
        List<Emission> out = new ArrayList<>();
        int tint = motif == RitualMotif.NONE ? color(scene) : motif.color();
        if (result == Resolution.SUCCESS) {
            if (elapsed < timing.infusionTicks()) {
                double p = elapsed / (double) timing.infusionTicks();
                if (motif != RitualMotif.NONE) {
                    double scale = 1 - p * .65;
                    double travel = (1 - Math.pow(.96, 6)) / .04;
                    for (var e : EnchantmentEffects.frame(motif, 80 + elapsed)) {
                        if (e.brush() != Brush.SPARK) continue;
                        var source = e.position();
                        double x = source.x() * scale, y = source.y() * scale, z = source.z() * scale;
                        if (x * x + y * y + z * z < 1e-12) y = .025;
                        emit(out, Brush.SPARK, x, y, z, -x / travel, -y / travel, -z / travel, tint);
                    }
                    glyphs(out, elapsed, .35 * (1 - p) + .06, tint);
                } else {
                    for (int arm = 0; arm < 6; arm++) {
                        for (int tail = 0; tail < 4; tail++) {
                            double a = arm * Math.PI / 3 + elapsed * .19 - tail * .10;
                            double r = (.85 - p * .55) - tail * .055;
                            double x = Math.cos(a) * r, y = Math.sin(a * 2) * r * .55, z = Math.sin(a) * r;
                            // The spark's .96 drag reaches the item in six ticks, before its nine-tick fade ends.
                            double travel = (1 - Math.pow(.96, 6)) / .04;
                            emit(out, Brush.SPARK, x, y, z, -x / travel, -y / travel, -z / travel, tint);
                        }
                        if (elapsed % 3 == 0) {
                            double a = arm * Math.PI / 3 - elapsed * .12;
                            double r = .4 * (1 - p) + .08;
                            emit(out, Brush.GLYPH, Math.cos(a) * r, Math.sin(a * 2) * r,
                                Math.sin(a) * r, -Math.cos(a) * r / 12, -Math.sin(a * 2) * r / 12,
                                -Math.sin(a) * r / 12, tint);
                        }
                    }
                }
            } else if (elapsed < timing.infusionTicks() + timing.sealTicks()) {
                double p = (elapsed - timing.infusionTicks()) / (double) timing.sealTicks();
                ring(out, 20, .22 * (1 - p) + .025, 0, elapsed * .2, tint, -.025);
                ring(out, 12, .12, .12 * (1 - p), -elapsed * .2, GOLD, -.012);
            } else {
                double remaining = 1 - (elapsed - timing.infusionTicks() - timing.sealTicks())
                    / (double) timing.returnTicks();
                int count = (int) Math.ceil(remaining * 12);
                // A small, fading wake accompanies descent instead of leaving another broad cloud behind.
                ring(out, count, .06 + remaining * .11, .05, elapsed * .15, tint, -.005);
            }
        } else {
            if (elapsed >= 12 || elapsed % 3 != 0) return List.of();
            for (int i = 0; i < 16 - elapsed; i++) {
                double a = i * Math.PI / 8;
                Brush brush = result == Resolution.LOCKED ? Brush.SOUL : Brush.SMOKE;
                emit(out, brush, Math.cos(a) * .45, -.1, Math.sin(a) * .45,
                    -Math.cos(a) * .015, result == Resolution.INTERRUPTED ? .015 : -.005, -Math.sin(a) * .015, tint);
            }
        }
        if (out.size() > MAX_PER_TICK) throw new IllegalStateException("ritual ending emission budget exceeded");
        return List.copyOf(out);
    }

    private static void glyphs(List<Emission> out, long tick, double r, int color) {
        if (tick % 4 != 0) return;
        for (int i = 0; i < 3; i++) {
            double a = tick * .08 + i * Math.PI * 2 / 3;
            emit(out, Brush.GLYPH, Math.cos(a) * r, .1, Math.sin(a) * r,
                -Math.sin(a) * .018, .008, Math.cos(a) * .018, color);
        }
    }

    private static int muted(int tint) {
        return (((tint >> 16 & 255) * 2 / 5) << 16) | (((tint >> 8 & 255) * 2 / 5) << 8) | (tint & 255) * 2 / 5;
    }

    private static void ring(List<Emission> out, int count, double r, double y, double spin, int color, double radial) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count + spin;
            emit(out, Brush.SPARK, Math.cos(a) * r, y, Math.sin(a) * r,
                Math.cos(a) * radial, .002, Math.sin(a) * radial, color);
        }
    }

    private static void emit(List<Emission> out, Brush brush, double x, double y, double z,
                             double vx, double vy, double vz, int color) {
        out.add(new Emission(brush, new Point(x, y, z), new Point(vx, vy, vz), color));
    }
}
