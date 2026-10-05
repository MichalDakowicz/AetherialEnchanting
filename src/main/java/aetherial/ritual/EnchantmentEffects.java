package aetherial.ritual;

import java.util.ArrayList;
import java.util.List;
import aetherial.ritual.RitualChoreography.Brush;
import aetherial.ritual.RitualChoreography.Emission;
import aetherial.ritual.RitualChoreography.Point;

/** Moving power silhouettes shared by runtime and deterministic previews. */
public final class EnchantmentEffects {
    public enum Shape { NONE, FIRE, SHIELD, SLASH, CROSS, WEB, WAVE, FEATHER, THORNS, CRYSTAL,
        WATER, BUBBLES, SPEED, GEAR, WEAVE, GEMS, COINS, SHELL, EIGHT, LIGHTNING, WINGS,
        CLOCK, ROOTS, EYE, STAIRS, LADDER, REACH, ARROW, RETURN, TRIDENT, TARGET, PORTAL,
        BOUNCE, HOOK, FURROWS, TREE, SEEDS, WEIGHT, CRACK, CHAINS, DUSK, FOOTSTEPS, HAMMER, INSIGHT, SILENCE, BRUSH, SHEARS, STRIP, MAGNET, SIFT, STAGGER }

    private EnchantmentEffects() {}

    public static List<Emission> frame(RitualMotif motif, long tick) {
        if (motif == RitualMotif.NONE) return List.of();
        List<Emission> out = new ArrayList<>();
        int v = motif.variant();
        double spin = tick * .10, pulse = (tick % 24) / 24.0;
        for (int i = 0; i < 32; i++) {
            double t = i / 31.0, a = t * Math.PI * 2;
            double x = 0, y = 0, z = 0, vx = 0, vy = 0, vz = 0;
            int lane = i / 8;
            double f = (i % 8) / 7.0;
            switch (motif.shape()) {
                case NONE -> { continue; }
                case FIRE -> {
                    if (v == 0) { // Fire Aspect: two tongues climb around the item.
                        a = spin + (i % 16) * .27 + (i / 16) * Math.PI;
                        double r = .42 + .26 * (1 - (i % 16) / 15.0);
                        x = Math.cos(a) * r; z = Math.sin(a) * r; y = -.65 + (i % 16) * .08;
                        vx = -Math.sin(a) * .025; vz = Math.cos(a) * .025; vy = .025;
                    } else if (v == 1) { // Auto Smelt: furnace bellows fold in from four corners.
                        a = lane * Math.PI / 2;
                        double r = 1.15 - f * .8;
                        x = Math.cos(a) * r; z = Math.sin(a) * r; y = -.55 + Math.sin(t * Math.PI * 4 + spin) * .15;
                        vx = -x * .025; vz = -z * .025; vy = .012;
                    } else if (v == 2) { // Rocketeer: paired exhaust streams point down.
                        x = (i < 16 ? -1 : 1) * (.25 + (i % 16) * .022);
                        y = .2 - (i % 16) * .075; z = Math.sin(spin + i) * .04; vy = -.045;
                    } else { // Tamed Flame: a small contained flame above a closed hearth ring.
                        double r = i < 16 ? .64 : .25 * (1 - (i % 16) / 16.0);
                        x = Math.cos(a) * r; z = Math.sin(a) * r;
                        y = i < 16 ? -.55 : -.45 + (i % 16) * .055;
                        vy = i < 16 ? 0 : .015;
                    }
                }
                case SHIELD -> {
                    a = f * Math.PI * 2;
                    if (v == 0) {
                        y = (lane - 1.5) * .38; double r = Math.sqrt(1.15 - y * y);
                        x = Math.cos(a + spin * .15) * r; z = Math.sin(a + spin * .15) * r;
                    } else if (v == 1) {
                        x = Math.cos(a) * 1.05; z = Math.sin(a) * 1.05; y = -.6 + lane * .4;
                        vx = x * .025; vz = z * .025; // Fire Protection repels embers.
                    } else if (v == 2) {
                        double r = .7 + pulse * .45, face = lane * Math.PI / 2;
                        x = Math.cos(face) * r + Math.sin(face) * Math.sin(a) * .45;
                        z = Math.sin(face) * r - Math.cos(face) * Math.sin(a) * .45; y = Math.cos(a) * .55;
                        vx = Math.cos(face) * .012; vz = Math.sin(face) * .012;
                    } else {
                        double face = lane * Math.PI / 2 + spin * .12, r = 1.3 - f * .56;
                        x = Math.cos(face) * r; z = Math.sin(face) * r; y = Math.sin(a) * .25;
                        vx = -x * .015; vz = -z * .015;
                    }
                }
                case SLASH -> {
                    if (v == 2) {
                        // A narrow rising cut parts two green arcs; neither existing weapon slash uses this plane.
                        x = i < 16 ? -.65 + (i % 16) * .087 : Math.sin(a) * .75;
                        y = i < 16 ? -.65 + (i % 16) * .087 : .15 + Math.cos(a) * .3;
                        z = i < 16 ? 0 : (i < 24 ? -.22 : .22);
                        vx = i < 16 ? .025 : Math.signum(x) * .015; vy = .015;
                        break;
                    }
                    a = -.9 + (i % 16) * .13 + spin;
                    double r = v == 0 ? .9 : 1.3;
                    x = Math.cos(a) * r; y = v == 0 ? (i < 16 ? 1 : -1) * Math.sin(a) * .6 : -.25;
                    z = v == 0 ? (i / 16 - .5) * .25 : Math.sin(a) * r;
                    vx = -Math.sin(a) * .04; vz = v == 0 ? 0 : Math.cos(a) * .04;
                }
                case CROSS -> {
                    x = i < 16 ? 0 : ((i % 16) / 15.0 - .5) * 1.35;
                    y = i < 16 ? t * 2.2 - .55 : .25; z = Math.sin(spin) * .08; vy = .008;
                }
                case HAMMER -> {
                    if (i < 16) {
                        a = (i / 15.0) * Math.PI * 2;
                        x = Math.cos(a) * .6; y = .6 + Math.sin(a) * .23;
                    } else { x = .1 + (i - 16) * .018; y = .4 - (i - 16) * .075; }
                    z = Math.sin(spin) * .10; vy = -.015;
                }
                case INSIGHT -> {
                    a = t * Math.PI * 4 + spin;
                    double r = .20 + t * .50;
                    x = Math.cos(a) * r; z = Math.sin(a) * r; y = -.55 + t * 1.65;
                    vy = .02;
                }
                case SILENCE -> {
                    a = f * Math.PI * 2;
                    double r = .3 + lane * .18 - pulse * .15;
                    x = Math.cos(a) * r; z = Math.sin(a) * r; y = -.45 + lane * .14;
                    vx = -x * .015; vz = -z * .015;
                }
                case BRUSH -> {
                    if (i < 16) { x = .18; y = .85 - i * .062; }
                    else { x = (i - 23.5) * .065; y = -.20 - Math.abs(x) * .65; }
                    z = Math.sin(spin) * .08; vx = Math.sin(spin) * .015;
                }
                case MAGNET -> {
                    if (i < 24) {
                        a = Math.PI + (i / 23.0) * Math.PI;
                        x = Math.cos(a) * .55; y = Math.sin(a) * .55 + .3;
                    } else {
                        x = (i < 28 ? -1 : 1) * (.9 - pulse * .5);
                        y = .55 - (i % 4) * .12; vx = -Math.signum(x) * .03;
                    }
                    z = Math.sin(spin) * .08;
                }
                case SIFT -> {
                    if (i < 24) {
                        x = (i % 6 - 2.5) * .2; z = (i / 6 - 1.5) * .2;
                        y = .18 + Math.sin(spin) * .05;
                    } else {
                        x = (i % 4 - 1.5) * .22; z = (i / 4 - 6.5) * .22;
                        y = -.15 - pulse * .55; vy = -.018;
                    }
                }
                case STAGGER -> {
                    double swing = Math.sin(Math.floor(tick / 8.0) * .6) * .5;
                    if (i < 16) {
                        a = Math.PI + i * Math.PI / 15;
                        x = Math.cos(a) * .75; y = Math.sin(a) * .4 + .5;
                    } else {
                        double distance = (i - 16) / 15.0;
                        x = Math.sin(swing) * distance; y = .5 - Math.cos(swing) * distance;
                    }
                    z = -.18;
                }
                case STRIP -> {
                    a = lane * Math.PI / 2;
                    double radius = lane < 2 ? .38 : .38 + pulse * .45;
                    x = Math.cos(a) * radius; z = Math.sin(a) * radius;
                    y = -.7 + f * 1.4;
                    vx = lane < 2 ? 0 : Math.cos(a) * .025;
                    vz = lane < 2 ? 0 : Math.sin(a) * .025;
                }
                case SHEARS -> {
                    if (i < 16) {
                        double side = i < 8 ? -1 : 1;
                        a = (i % 8) * Math.PI / 4;
                        x = side * .3 + Math.cos(a) * .22; y = -.4 + Math.sin(a) * .22;
                    } else {
                        double side = i < 24 ? -1 : 1;
                        x = side * (.1 + f * .45); y = -.12 + f * .95;
                    }
                    z = Math.sin(spin) * .06;
                }
                case WEB, CRYSTAL, THORNS -> {
                    if (motif.shape() == Shape.CRYSTAL && v == 2) {
                        // Prospector traces four square ore pockets, while both ice motifs radiate splinters.
                        double side = f * 4;
                        x = (lane % 2 - .5) * .9 + (side < 1 ? -.23 + side * .46
                            : side < 2 ? .23 : side < 3 ? .23 - (side - 2) * .46 : -.23);
                        y = (lane / 2 - .5) * .9 + (side < 1 ? -.23
                            : side < 2 ? -.23 + (side - 1) * .46 : side < 3 ? .23 : .23 - (side - 3) * .46);
                        z = Math.sin(spin * .3) * .12;
                        break;
                    }
                    int arms = motif.shape() == Shape.CRYSTAL ? 6 : motif.shape() == Shape.WEB ? 8 : 4;
                    a = (i % arms) * Math.PI * 2 / arms + spin * .12;
                    double r = .25 + (i / arms) * .12;
                    x = Math.cos(a) * r; z = Math.sin(a) * r;
                    y = motif.shape() == Shape.THORNS ? Math.abs(Math.sin(a * 2 + spin)) * .55 - .25 : -.45;
                    if (motif.shape() == Shape.WEB) y += Math.sin(r * 14) * .07;
                    if (motif.shape() == Shape.CRYSTAL && v == 1) {
                        // Upright splinters distinguish combat ice from Frost Walker's ground crystal.
                        x *= .65; z *= .65;
                        y = -.5 + (i / arms) * .24;
                        vy = .025;
                    }
                }
                case WAVE -> {
                    a = f * Math.PI * 2;
                    double r = .25 + ((pulse + lane * .24) % 1) * 1.05;
                    x = Math.cos(a) * r; z = Math.sin(a) * r;
                    y = switch (v) { case 0 -> -.3; case 1 -> lane * .15 - .2;
                        case 2 -> -.6 + lane * .35; case 3 -> lane % 2 == 0 ? -.2 : .3;
                        default -> Math.sin(a + spin) * .35; };
                    if (v == 1) { double old = z; z = y; y = old; }
                    vx = x * .014; vz = z * .014; vy = v == 2 ? .02 : 0;
                }
                case FEATHER -> {
                    x = (lane - 1.5) * .5 + Math.sin(spin + lane) * .12;
                    y = .65 - ((pulse + f * .35) % 1) * 1.2;
                    z = Math.sin(f * Math.PI * 2) * .22;
                    if (v == 1) y = -y;
                    vy = v == 0 ? -.016 : .028;
                }
                case WATER -> {
                    a += spin * (v == 1 ? -1 : 1);
                    double r = v == 2 ? .4 + t * .6 : 1.0;
                    x = Math.cos(a) * r; z = Math.sin(a) * r;
                    y = v == 0 ? Math.sin(a * 2 + spin) * .25 : v == 1 ? -.55 + Math.sin(a) * .15 : -.65 + t * 1.3;
                    vx = -Math.sin(a) * .025; vz = Math.cos(a) * .025; vy = v == 2 ? .02 : 0;
                }
                case BUBBLES -> {
                    a = f * Math.PI * 2;
                    double r = .15 + lane * .055;
                    x = (lane - 1.5) * .45 + Math.cos(a) * r; y = Math.sin(a) * r;
                    z = Math.sin(spin + lane) * .2;
                    if (v == 0) y += -.6 + ((pulse + lane * .25) % 1) * 1.2;
                    else { z += -.9 + pulse * 1.8; vz = .04; }
                    vy = v == 0 ? .025 : 0;
                }
                case SPEED -> {
                    x = -1.3 + f * 1.05; z = (lane - 1.5) * .27;
                    y = v == 0 ? -.5 + Math.sin(spin + lane) * .09 : -.7;
                    vx = v == 0 ? .06 : .025;
                }
                case GEAR -> {
                    a += spin * (v == 1 ? -1.8 : v == 2 ? .65 : 1);
                    double r = (i % 4 < 2 ? .9 : .73) + v * .08;
                    x = Math.cos(a) * r; y = Math.sin(a) * r;
                    z = v == 2 ? (i % 2 == 0 ? -.2 : .2) : 0;
                    vx = -Math.sin(a) * .02; vy = Math.cos(a) * .02;
                }
                case WEAVE -> {
                    x = (t - .5) * 1.5;
                    y = Math.sin(t * Math.PI * (v == 0 ? 6 : 12) + spin) * .16;
                    z = v == 0 ? Math.cos(t * Math.PI * 6 + spin) * .28 : (i % 2 == 0 ? -.2 : .2);
                    vx = v == 0 ? .005 : (i % 2 == 0 ? .018 : -.018);
                }
                case GEMS, COINS -> {
                    a = f * Math.PI * 2;
                    double orbit = spin * .35 + lane * Math.PI / 2;
                    double r = motif.shape() == Shape.GEMS ? .19 * (i % 2 == 0 ? 1 : .6) : .15;
                    x = Math.cos(orbit) * .82 + Math.cos(a) * r; z = Math.sin(orbit) * .82;
                    y = Math.sin(a) * r + (v == 0 ? Math.sin(orbit * 2) * .2 : -.5 + pulse * .8);
                    vy = v == 1 ? .02 : .005;
                }
                case SHELL -> {
                    a += spin * .2;
                    double r = v == 0 ? .75 + (i % 4) * .04 : .2 + t * .85;
                    x = Math.cos(a * (v == 0 ? 1 : 2)) * r; z = Math.sin(a * (v == 0 ? 1 : 2)) * r;
                    y = v == 0 ? Math.sin(a * 4) * .4 : -.4 + t * .8;
                }
                case EIGHT -> {
                    a += spin * .6; x = Math.sin(a); z = Math.sin(a * 2) * .4;
                    y = v == 0 ? 0 : Math.cos(a) * (v == 1 ? .65 : .3);
                    if (v == 2) { vx = -x * .035; vy = -y * .035; vz = -z * .035; }
                }
                case LIGHTNING -> {
                    double kink = (i % 2 == 0 ? -.08 : .08) * Math.sin(spin * 3 + lane);
                    if (v == 3) { x = kink + (lane - 1.5) * f * .30; y = 1.35 - f * 2.0; z = (lane % 2 == 0 ? -.12 : .12) * f; }
                    else if (v == 1) { x = (lane - 1.5) * .22 + kink; y = 1.1 - f * 1.65; z = .05; }
                    else { a = lane * Math.PI / 2 + spin * .15;
                        x = Math.cos(a) * (.2 + f) + kink; z = Math.sin(a) * (.2 + f);
                        y = v == 0 ? -.3 + f * .65 : Math.sin(f * Math.PI * 3 + spin) * .4; }
                }
                case WINGS -> {
                    f = (i % 16) / 15.0; double side = i < 16 ? -1 : 1;
                    x = side * (.2 + f * 1.25); y = Math.sin(f * Math.PI) * (.45 + Math.sin(spin) * .12);
                    z = -.15 + f * .3; vx = side * .008;
                }
                case CLOCK -> {
                    x = Math.cos(a) * (v == 0 ? .9 : 1.15); z = Math.sin(a) * (v == 0 ? .9 : .55);
                    y = v == 0 ? (i % 4 == 0 ? .55 : .45) : -.6;
                    // Stasis grains and the suspension platform remain motionless.
                }
                case ROOTS, TREE, SEEDS -> {
                    a = lane * Math.PI / 2 + spin * .1;
                    double r = motif.shape() == Shape.TREE ? f * .75 : motif.shape() == Shape.SEEDS ? .2 + f * .75 : (1 - f) * .9;
                    x = Math.cos(a) * r; z = Math.sin(a) * r;
                    y = motif.shape() == Shape.TREE ? -.65 + f * 1.35 : motif.shape() == Shape.SEEDS ? -.6 + Math.sin(f * Math.PI) * .65
                        : v == 0 ? -.65 + f * 1.2 : v == 1 ? -.75 + f * .25 : -.7 + f * 1.3;
                    vy = motif.shape() == Shape.SEEDS || v == 0 ? .015 : v == 2 ? .03 : -.006;
                }
                case EYE -> {
                    x = (t - .5) * 2.2; y = Math.sin(t * Math.PI) * (i % 2 == 0 ? .38 : -.38); z = Math.sin(spin) * .1;
                    if (i > 12 && i < 20) { x = Math.cos(a * 4 + spin) * .2; y = Math.sin(a * 4 + spin) * .2; }
                }
                case FOOTSTEPS -> {
                    double side = i < 16 ? -1 : 1;
                    double outline = (i % 16) / 16.0 * Math.PI * 2;
                    x = side * .38 + Math.cos(outline) * (.18 + v * .035);
                    z = Math.sin(outline) * (.42 - v * .06) + side * Math.sin(spin) * .12 * v;
                    y = -.6 + v * .07;
                    vy = v == 0 ? .025 : .008;
                    if (v == 3) {
                        // Wide, motionless soles with descending sparks suggest planted armored feet.
                        z = Math.sin(outline) * .44; y = -.64; vy = -.015;
                    }
                }
                case STAIRS, LADDER -> {
                    if (motif.shape() == Shape.STAIRS) {
                        x = -.9 + lane * .5 + f * .385; y = -.6 + lane * .35; z = -.1;
                    } else {
                        y = -.7 + t * 1.4; x = i % 4 < 2 ? -.45 : .45;
                        if (i % 4 == 0) x = -.45 + ((tick + i) % 8) * .12;
                    }
                    vy = .015;
                }
                case REACH -> {
                    a = lane * Math.PI / 2; double r = .18 + f * 1.12;
                    x = Math.cos(a) * r; z = Math.sin(a) * r;
                    y = v == 0 ? Math.sin(t * Math.PI * 4) * .08 : -.1 + Math.sin(t * Math.PI * 8 + spin) * .3;
                    vx = x * (v == 0 ? .012 : -.014); vz = z * (v == 0 ? .012 : -.014);
                }
                case ARROW, TRIDENT -> {
                    double offset = motif.shape() == Shape.TRIDENT ? (lane - 1.5) * .25 : v == 2 ? (lane - 1.5) * .4 : .08 * lane;
                    x = -.9 + f * 1.8; y = offset; z = v == 2 ? offset * .65 : v == 3 ? -.35 + lane * .23 : 0;
                    if (v == 0 && motif.shape() == Shape.ARROW) y += Math.sin(f * Math.PI) * .35;
                    if (v == 4) { y += -.45 + f * .8; z = (lane - 1.5) * .17; }
                    if (i % 8 > 5) y += (i % 2 == 0 ? 1 : -1) * (1 - f) * 1.2;
                    vx = v == 1 ? .025 : .04;
                }
                case RETURN -> {
                    a = -.7 + t * Math.PI * 1.7 + spin * .35; double r = 1.0 - t * (v == 2 ? .65 : .35);
                    x = Math.cos(a) * r; z = Math.sin(a) * r;
                    y = v == 0 ? Math.sin(a) * .25 : v == 1 ? -.3 + t * .6 : v == 2 ? .45 - t * .65 : -.2 - t * .5;
                    vx = -x * .022; vz = -z * .022; vy = v == 3 ? -.018 : 0;
                }
                case TARGET -> {
                    if (v == 0) {
                        x = Math.cos(a + spin * .1) * .85; y = Math.sin(a + spin * .1) * .85; z = .1;
                        if (i % 8 == 0) { x *= .55; y *= .55; }
                    } else {
                        double r = f * .84; a = lane * Math.PI / 2;
                        x = Math.cos(a) * r; z = Math.sin(a) * r; y = -.6;
                        if (i < 8) { x = 0; z = 0; y = -.6 + f * 1.33; }
                    }
                }
                case PORTAL -> {
                    a = (i % 16) * Math.PI / 8 + spin;
                    x = Math.cos(a) * .52; y = Math.sin(a) * .52; z = (i / 16 - .5) * 1.2;
                    vz = i < 16 ? .035 : -.035;
                }
                case BOUNCE -> {
                    double[] xs = {-1.1, .8, -.55, 1.05, -1.1}, ys = {-.55, .45, .7, -.4, -.55};
                    x = xs[lane] + (xs[lane + 1] - xs[lane]) * f;
                    y = ys[lane] + (ys[lane + 1] - ys[lane]) * f; z = Math.sin(spin) * .15;
                    vx = (xs[lane + 1] - xs[lane]) * .025; vy = (ys[lane + 1] - ys[lane]) * .025;
                }
                case HOOK -> {
                    int hook = v == 3 ? i / 16 : 0; f = v == 3 ? (i % 16) / 15.0 : t; a = f * Math.PI * 1.7;
                    x = Math.cos(a) * .45 + (v == 3 ? (hook - .5) * .85 : 0);
                    y = .6 - f * 1.2; z = Math.sin(a) * .35;
                    if (v == 1) { y = -.6 + f * 1.2; vy = .015; }
                    if (v == 2) { x += Math.sin(spin) * .25; vx = -x * .025; }
                }
                case FURROWS -> {
                    x = -.9 + f * 1.8; z = (lane - 1.5) * .4; y = -.65;
                    if (v == 1) { y += Math.sin(f * Math.PI + spin) * .2; vx = -x * .018; vz = -z * .018; vy = .02; }
                    else vx = .02;
                }
                case WEIGHT -> {
                    a = f * Math.PI * 2; double r = .85 - lane * .13;
                    x = Math.cos(a) * r; z = Math.sin(a) * r;
                    y = .75 - lane * .4 - (v == 0 ? pulse * .15 : pulse * .35); vy = v == 0 ? -.015 : -.035;
                }
                case CRACK -> {
                    a = lane * Math.PI / 2; double r = .12 + f, kink = i % 2 == 0 ? -.07 : .07;
                    x = Math.cos(a) * r + kink; z = Math.sin(a) * r;
                    y = v == 0 ? f * .7 - .3 : v == 1 ? -.5 + Math.sin(f * 8) * .08 : .6 - f * 1.1;
                    vx = v == 1 ? x * .02 : -x * .018; vz = v == 1 ? z * .02 : -z * .018;
                }
                case CHAINS -> {
                    a = f * Math.PI * 2; x = Math.cos(a) * .2; y = -.55 + lane * .35 + Math.sin(a) * .25;
                    z = lane % 2 == 0 ? 0 : x; if (lane % 2 == 1) x = 0;
                }
                case DUSK -> {
                    a += spin * .25; double r = v == 0 ? 1.1 - pulse * .65 : .8;
                    x = Math.cos(a) * r; y = Math.sin(a) * r * .7; z = v == 0 ? .1 + t * .4 : Math.sin(a * 2) * .35;
                    vx = -x * .012; vy = -.012;
                }
            }
            out.add(new Emission(Brush.SPARK, new Point(x, y, z), new Point(vx, vy, vz), motif.color()));
            if (i % 8 == 0 && tick % 3 == 0 && motif.accent() != Brush.SPARK) {
                // Sparse native accents preserve the silhouette and avoid long-lived cloud accumulation.
                out.add(new Emission(motif.accent(), new Point(x, y, z), new Point(vx, vy, vz), motif.color()));
            }
        }
        return List.copyOf(out);
    }
}
