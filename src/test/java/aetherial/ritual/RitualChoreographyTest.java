package aetherial.ritual;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RitualChoreographyTest {
    @Test
    void everyTaskAndMotifStaysWithinLocalEmissionBudget() {
        for (var kind : RitualKind.values()) {
            for (var scene : RitualScene.values()) {
                for (var motif : RitualMotif.values()) {
                    for (long tick = 0; tick < kind.durationTicks(); tick++) {
                        var plan = RitualChoreography.frame(scene, motif, tick, kind.durationTicks());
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
    void unknownPowersUseTaskIdentityWithoutInventedMotifs() {
        assertEquals(RitualMotif.NONE, RitualMotif.forEnchantment("other:unknown"));
        assertEquals(RitualMotif.FORGE, RitualMotif.forEnchantment("minecraft:flame"));
        assertEquals(RitualMotif.SURGE, RitualMotif.forEnchantment("aetherial:arcing"));
        assertEquals(RitualMotif.WINGS, RitualMotif.forEnchantment("aetherial:phantom_mantle"));
    }
}
