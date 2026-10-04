package aetherial.ritual;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RitualChoreographyTest {
    @Test
    void everyTaskAndMotifStaysWithinLocalEmissionBudget() {
        for (var timing : RitualTiming.values()) {
            for (var scene : RitualScene.values()) {
                for (var motif : RitualMotif.values()) {
                    for (long tick = 0; tick < timing.workTicks(); tick++) {
                        var plan = RitualChoreography.frame(scene, motif, tick, timing.workTicks());
                        assertFalse(plan.isEmpty(), "work remains visible between phase beats");
                        assertTrue(plan.size() <= RitualChoreography.MAX_PER_TICK);
                        for (var emission : plan) {
                            var p = emission.position();
                            var v = emission.velocity();
                            assertTrue(Double.isFinite(p.x()) && Double.isFinite(p.y()) && Double.isFinite(p.z()));
                            assertTrue(Double.isFinite(v.x()) && Double.isFinite(v.y()) && Double.isFinite(v.z()));
                            assertTrue(Math.sqrt(p.x() * p.x() + p.y() * p.y() + p.z() * p.z()) <= RitualChoreography.REACH,
                                "emission escaped the item's working space");
                        }
                    }
                }
            }
        }
    }

    @Test
    void staleAndFutureSnapshotsEmitNothing() {
        assertTrue(RitualChoreography.frame(RitualScene.GLYPH_LOOM, RitualMotif.NONE, -1, 80).isEmpty());
        assertTrue(RitualChoreography.frame(RitualScene.GLYPH_LOOM, RitualMotif.NONE, 80, 80).isEmpty());
        assertEquals(RitualChoreography.frame(RitualScene.LIVING_FOLIO, RitualMotif.WINGS, 43, 80),
            RitualChoreography.frame(RitualScene.LIVING_FOLIO, RitualMotif.WINGS, 43, 80));
    }

    @Test
    void extractionPeelsOutwardAndQuietWorkHasDifferentMotion() {
        var extraction = RitualChoreography.frame(RitualScene.UNBINDING_THREAD, RitualMotif.NONE, 31, 60);
        assertNotEquals(extraction, RitualChoreography.frame(RitualScene.LIVING_FOLIO, RitualMotif.NONE, 31, 60));
        assertNotEquals(extraction, RitualChoreography.frame(RitualScene.WARDED_SEVERANCE, RitualMotif.NONE, 31, 60));
        for (var emission : extraction) {
            var p = emission.position();
            var v = emission.velocity();
            if (p.x() * p.x() + p.z() * p.z() > .09) {
                assertTrue(p.x() * v.x() + p.z() * v.z() > 0, "peeled glyph must leave the item");
            }
        }
    }

    @Test
    void unsuccessfulConclusionsNeverEmitCelebration() {
        for (var resolution : RitualChoreography.Resolution.values()) {
            var ending = RitualChoreography.finish(RitualScene.WARDED_SEVERANCE, RitualMotif.SURGE, resolution);
            assertFalse(ending.isEmpty());
            boolean celebration = ending.stream().anyMatch(e -> e.brush() == RitualChoreography.Brush.GLYPH);
            assertEquals(resolution == RitualChoreography.Resolution.SUCCESS, celebration);
        }
        assertNotEquals(RitualChoreography.finish(RitualScene.WARDED_SEVERANCE, RitualMotif.NONE,
                RitualChoreography.Resolution.FAILURE),
            RitualChoreography.finish(RitualScene.WARDED_SEVERANCE, RitualMotif.NONE,
                RitualChoreography.Resolution.LOCKED));
    }

    @Test
    void successStreamsReachItemBeforeSparkFadeAndTaperDuringReturn() {
        double travel = (1 - Math.pow(.96, 6)) / .04;
        for (var scene : RitualScene.values()) {
            for (var motif : RitualMotif.values()) {
                for (var timing : RitualTiming.values()) {
                    for (int tick = 0; tick < timing.endingTicks(); tick++) {
                        var plan = RitualChoreography.endingFrame(scene, motif, RitualChoreography.Resolution.SUCCESS, timing, tick);
                        assertFalse(plan.isEmpty(), "success must visibly continue through the return");
                        assertTrue(plan.size() <= RitualChoreography.MAX_PER_TICK);
                        for (var e : plan) {
                            var p = e.position();
                            var v = e.velocity();
                            assertTrue(Math.sqrt(p.x() * p.x() + p.y() * p.y() + p.z() * p.z()) <= RitualChoreography.REACH);
                            if (tick < timing.infusionTicks() && e.brush() == RitualChoreography.Brush.SPARK) {
                                assertTrue(p.x() * v.x() + p.y() * v.y() + p.z() * v.z() < 0,
                                    "infusion energy must move into item");
                                assertEquals(0, p.x() + v.x() * travel, 1e-9);
                                assertEquals(0, p.y() + v.y() * travel, 1e-9);
                                assertEquals(0, p.z() + v.z() * travel, 1e-9);
                            }
                        }
                    }
                    assertTrue(RitualChoreography.endingFrame(scene, motif, RitualChoreography.Resolution.SUCCESS,
                            timing, timing.endingTicks() - 1).size()
                        < RitualChoreography.endingFrame(scene, motif, RitualChoreography.Resolution.SUCCESS,
                            timing, timing.infusionTicks() + timing.sealTicks()).size());
                    assertTrue(RitualChoreography.endingFrame(scene, motif, RitualChoreography.Resolution.SUCCESS,
                        timing, timing.endingTicks()).isEmpty());
                }
            }
        }
    }

    @Test
    void failedEndingsDissipateWithoutInfusionOrLateReplay() {
        for (var result : RitualChoreography.Resolution.values()) {
            if (result == RitualChoreography.Resolution.SUCCESS) continue;
            for (int tick = 0; tick < RitualTiming.CORE.endingTicks(); tick++) {
                assertTrue(RitualChoreography.endingFrame(RitualScene.GLYPH_LOOM, RitualMotif.WINGS, result, RitualTiming.CORE, tick)
                    .stream().allMatch(e -> e.brush() == RitualChoreography.Brush.SMOKE || e.brush() == RitualChoreography.Brush.SOUL));
            }
        }
        assertTrue(RitualChoreography.endingFrame(RitualScene.GLYPH_LOOM, RitualMotif.NONE,
            RitualChoreography.Resolution.SUCCESS, RitualTiming.CORE, -1).isEmpty());
    }

    @Test
    void unknownPowersUseTaskIdentityWithoutInventedMotifs() {
        assertEquals(RitualMotif.NONE, RitualMotif.forEnchantment("other:unknown"));
        assertEquals(RitualMotif.FLAME, RitualMotif.forEnchantment("minecraft:flame"));
        assertEquals(RitualMotif.SURGE, RitualMotif.forEnchantment("aetherial:arcing"));
        assertEquals(RitualMotif.WINGS, RitualMotif.forEnchantment("aetherial:phantom_mantle"));
    }

    @Test
    void everyShippedPowerHasItsOwnGeometryWithoutDependingOnTint() {
        var signatures = new java.util.HashMap<java.util.List<RitualChoreography.Emission>, RitualMotif>();
        for (var motif : RitualMotif.values()) {
            if (motif == RitualMotif.NONE) continue;
            var signature = new java.util.ArrayList<RitualChoreography.Emission>();
            for (long tick : new long[]{19, 39, 63}) {
                EnchantmentEffects.frame(motif, tick).stream().filter(e -> e.brush() == RitualChoreography.Brush.SPARK)
                    .map(e -> new RitualChoreography.Emission(e.brush(), e.position(), e.velocity(), 0))
                    .forEach(signature::add);
            }
            assertFalse(signature.isEmpty(), motif.name());
            assertNull(signatures.put(signature, motif), motif + " repeats another power's geometry");
            assertEquals(motif, RitualMotif.forEnchantment(motif.id()));
        }
        assertEquals(101, signatures.size());
    }

    @Test
    void fireAspectBurnsWhileProtectionBuildsAnUnmovingShell() {
        var fire = RitualChoreography.frame(RitualScene.GLYPH_LOOM, RitualMotif.FIRE_ASPECT, 8, 24);
        var protection = RitualChoreography.frame(RitualScene.GLYPH_LOOM, RitualMotif.PROTECTION, 8, 24);
        assertTrue(fire.stream().anyMatch(e -> e.brush() == RitualChoreography.Brush.FLAME));
        assertFalse(protection.stream().anyMatch(e -> e.brush() == RitualChoreography.Brush.FLAME));
        for (var scene : RitualScene.values()) {
            assertFalse(RitualChoreography.frame(scene, RitualMotif.PROTECTION, 8, 24).stream()
                .anyMatch(e -> e.brush() == RitualChoreography.Brush.FLAME), scene.name());
        }
        assertTrue(EnchantmentEffects.frame(RitualMotif.PROTECTION, 27).stream()
            .allMatch(e -> e.velocity().equals(new RitualChoreography.Point(0, 0, 0))));
        assertTrue(EnchantmentEffects.frame(RitualMotif.FIRE_PROTECTION, 27).stream()
            .allMatch(e -> e.position().x() * e.velocity().x() + e.position().z() * e.velocity().z() > 0));
    }

    @Test
    void mixedSelectionVisitsEveryPowerOnTheSameClockAndDoesNotLoseUnknownSlots() {
        var motifs = RitualMotif.selection(java.util.List.of("minecraft:sharpness", "minecraft:fire_aspect",
            "minecraft:sharpness", "other:unknown"));
        assertEquals(java.util.List.of(RitualMotif.FIRE_ASPECT, RitualMotif.SHARPNESS, RitualMotif.NONE), motifs);
        var seen = new java.util.HashSet<RitualMotif>();
        for (int tick = 0; tick < 24; tick++) {
            seen.add(RitualMotif.active(motifs, tick / 24.0));
            assertFalse(RitualChoreography.frame(RitualScene.GLYPH_LOOM, motifs, tick, 24).isEmpty());
        }
        assertEquals(java.util.Set.copyOf(motifs), seen);
        assertEquals(RitualMotif.NONE, RitualMotif.active(java.util.List.of(), .5));
        assertEquals(RitualMotif.NONE, RitualMotif.active(motifs, 1));
    }
}
