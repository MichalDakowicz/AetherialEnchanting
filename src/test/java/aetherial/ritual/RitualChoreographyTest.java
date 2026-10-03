package aetherial.ritual;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RitualChoreographyTest {
    @Test
    void extractionReversesThePhysicalSourcePath() {
        var source = new RitualChoreography.Point(-3, 0, 7);
        var item = new RitualChoreography.Point(2, 1.55, 1);
        assertEquals(source, RitualChoreography.strand(source, item, 0, false, 0));
        assertEquals(item, RitualChoreography.strand(source, item, 1, false, 0));
        assertEquals(item, RitualChoreography.strand(source, item, 0, true, 0));
        var end = RitualChoreography.strand(source, item, 1, true, 0);
        assertEquals(source.x(), end.x(), 1e-9);
        assertEquals(source.y(), end.y(), 1e-9);
        assertEquals(source.z(), end.z(), 1e-9);
    }

    @Test
    void everySceneStaysBoundedThroughoutExistingDurations() {
        for (var kind : RitualKind.values()) {
            for (var scene : RitualScene.values()) {
                for (long tick = 0; tick <= kind.durationTicks(); tick++) {
                    var points = RitualChoreography.frame(scene, kind.progress(tick), tick);
                    assertTrue(points.size() <= 16, "decorative emission must remain bounded");
                    for (var point : points) {
                        assertTrue(Double.isFinite(point.x()) && Double.isFinite(point.y()) && Double.isFinite(point.z()));
                        assertTrue(Math.abs(point.x()) <= 1 && Math.abs(point.y()) <= 1 && Math.abs(point.z()) <= 1,
                            "a local trace must leave the room and camera visible");
                    }
                }
            }
        }
    }

    @Test
    void quietAndRiskyWorkHaveDifferentShapesAndDirections() {
        assertNotEquals(RitualChoreography.frame(RitualScene.GLYPH_LOOM, .5, 30),
            RitualChoreography.frame(RitualScene.UNBINDING_THREAD, .5, 30));
        assertFalse(RitualScene.BORROWED_CROWN.outward());
        assertTrue(RitualScene.CROWN_SUNDERING.outward());
        assertEquals(RitualMotif.NONE, RitualMotif.forEnchantment("other:unknown"));
    }

    @Test
    void runtimeScenesAndMotifsHavePackagedGeometryAndClips() throws Exception {
        var assets = new java.util.HashSet<String>();
        for (var scene : RitualScene.values()) assets.add(scene.asset());
        for (var motif : RitualMotif.values()) if (motif.asset() != null) assets.add(motif.asset());
        for (String asset : assets) {
            for (String resource : new String[]{"geckolib/models/ritual/" + asset + ".geo.json",
                    "geckolib/animations/ritual/" + asset + ".animation.json"}) {
                try (var input = getClass().getClassLoader().getResourceAsStream("assets/aetherial/" + resource)) {
                    assertNotNull(input, "missing runtime resource " + resource);
                }
            }
        }
    }
}
