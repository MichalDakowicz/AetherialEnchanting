package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import aetherial.enchant.LandmarkBallistics.Kind;

class LandmarkBallisticsTest {
    private static final double EXACT = 1.0E-12;

    @Test
    void anArrowInWaterStepsItsUndraggedVelocityAndPaysTheDragAfterwards() {
        LandmarkBallistics arrow = new LandmarkBallistics(Kind.ARROW, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0);
        arrow.beginTick(false);
        arrow.endTick();

        arrow.beginTick(true);
        assertTrue(arrow.inWater());
        // The ray this tick is the velocity the arrow came in with; the draft stepped 0.6 of it.
        assertEquals(0.99F, arrow.stepX(), EXACT);
        assertEquals(-0.05, arrow.stepY(), EXACT);
        // The stored movement is already dragged, which is what the game sizes its entity search by.
        assertEquals((double)0.99F * 0.6F, arrow.motionX(), EXACT);
        arrow.endTick();

        assertEquals(1.0 + 0.99F, arrow.x(), EXACT);
        assertEquals(-0.05, arrow.y(), EXACT);
        // In water: no air drag on top of the water inertia, then gravity.
        assertEquals((double)0.99F * 0.6F, arrow.motionX(), EXACT);
        assertEquals(-0.05 * 0.6F - 0.05, arrow.motionY(), EXACT);
    }

    @Test
    void aPearlTakesGravityAndDragBeforeItMoves() {
        LandmarkBallistics pearl = new LandmarkBallistics(Kind.PEARL, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0);
        pearl.beginTick(false);
        assertEquals(0.99F, pearl.stepX(), EXACT);
        assertEquals(-0.03 * 0.99F, pearl.stepY(), EXACT);
        pearl.endTick();
        assertEquals(0.99F, pearl.x(), EXACT);
        assertEquals(-0.03 * 0.99F, pearl.y(), EXACT);

        pearl.beginTick(true);
        assertEquals((double)0.99F * 0.8F, pearl.stepX(), EXACT);
        assertEquals((-0.03 * 0.99F - 0.03) * 0.8F, pearl.stepY(), EXACT);
        pearl.endTick();
        assertEquals((double)0.99F + (double)0.99F * 0.8F, pearl.x(), EXACT);
    }

    @Test
    void theFirstTickIsAnAirTickEvenForAShotFiredUnderwater() {
        LandmarkBallistics arrow = new LandmarkBallistics(Kind.ARROW, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0);
        arrow.beginTick(true);
        assertFalse(arrow.inWater());
        arrow.endTick();
        assertEquals(0.99F, arrow.motionX(), EXACT);

        LandmarkBallistics pearl = new LandmarkBallistics(Kind.PEARL, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0);
        pearl.beginTick(true);
        assertFalse(pearl.inWater());
        assertEquals(0.99F, pearl.stepX(), EXACT);
    }

    @Test
    void bubblestreamFliesThroughWaterAsThroughAir() {
        LandmarkBallistics wet = new LandmarkBallistics(Kind.BUBBLESTREAM_ARROW, 0.0, 0.0, 0.0, 1.0, 0.2, 0.0);
        LandmarkBallistics dry = new LandmarkBallistics(Kind.ARROW, 0.0, 0.0, 0.0, 1.0, 0.2, 0.0);
        for (int tick = 0; tick < 20; tick++) {
            wet.beginTick(true);
            dry.beginTick(false);
            wet.endTick();
            dry.endTick();
        }
        assertEquals(dry.x(), wet.x(), EXACT);
        assertEquals(dry.y(), wet.y(), EXACT);
        assertEquals(dry.motionY(), wet.motionY(), EXACT);
    }

    @Test
    void theEntityMarginGrowsFromTheThirdTickAsTheGameCountsThem() {
        LandmarkBallistics arrow = new LandmarkBallistics(Kind.ARROW, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0);
        float[] expected = {0.0F, 0.0F, 0.05F, 0.1F, 0.15F, 0.2F, 0.25F, 0.3F, 0.3F, 0.3F};
        for (float margin : expected) {
            arrow.beginTick(false);
            assertEquals(margin, arrow.entityMargin(), 1.0E-6F);
            arrow.endTick();
        }
    }

    @Test
    void aShotAboveTheBuildLimitKeepsFlyingAndEndsOnlyBelowTheWorld() {
        LandmarkBallistics arrow = new LandmarkBallistics(Kind.ARROW, 0.0, 300.0, 0.0, 0.0, 4.8, 0.0);
        double highest = arrow.y();
        while (!arrow.finished(-64.0)) {
            arrow.beginTick(false);
            arrow.endTick();
            highest = Math.max(highest, arrow.y());
        }
        assertTrue(highest > 320.0, "the lob never rose past the build limit, so this proves nothing");
        assertTrue(arrow.y() < -64.0, "the flight ended somewhere other than the world's floor");
        assertTrue(arrow.ticks() < LandmarkBallistics.MAX_TICKS, "the cost guard, not the floor, ended it");
    }

    @Test
    void theCostGuardEndsAFlightThatNeverReachesTheFloor() {
        LandmarkBallistics sinking = new LandmarkBallistics(Kind.ARROW, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        int ticks = 0;
        while (!sinking.finished(-10000.0)) {
            sinking.beginTick(true);
            sinking.endTick();
            ticks++;
        }
        assertEquals(LandmarkBallistics.MAX_TICKS, ticks);
        // Drag holds a plain arrow's sink to an eighth of a block a tick, the figure the cap's comment rests on.
        assertEquals(-0.125, sinking.motionY(), 1.0E-6);
    }
}
