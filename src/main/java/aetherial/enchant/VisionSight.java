package aetherial.enchant;

/** The small amount of shared timing and level logic behind Vision's client-rendered sight. */
public final class VisionSight {
    /** Level II is the first level that adds dark vision; level I only changes underwater fog. */
    public static final int DARK_VISION_LEVEL = 2;

    /** The far plane extends by this fraction of its vanilla value, with render distance still setting the cap. */
    public static final float UNDERWATER_FOG_ADVANCE = 0.35F;

    /** Vision helps in darkness, while stronger vanilla night-vision or conduit lighting remains in control. */
    public static final float DARK_VISION_INTENSITY = 0.4F;

    /** Reviewed one-and-a-half-second blackout at 20 ticks per second. */
    public static final long BLACKOUT_TICKS = 30L;

    private VisionSight() {}

    public static boolean hasDarkVision(int level) {
        return level >= DARK_VISION_LEVEL;
    }

    /**
     * Extends the vanilla underwater far plane by a fraction of its current range, bounded by render distance.
     *
     * <p>A relative increase keeps the tuning stable as view distance changes, while the cap prevents underwater fog
     * from extending beyond the ordinary horizon. The caller leaves the vanilla near plane and water color alone.
     */
    public static float underwaterFarPlane(float environmentalEnd, float renderDistanceEnd) {
        return Math.min(environmentalEnd * (1.0F + UNDERWATER_FOG_ADVANCE), renderDistanceEnd);
    }

    /**
     * Adds Vision's minimum dark-light response without dimming a stronger vanilla source.
     *
     * <p>Night-vision and conduit effects share this lightmap field, so replacing a stronger value would make Vision
     * interfere with something the player already earned.
     */
    public static float darkVisionIntensity(float vanillaIntensity) {
        return Math.max(vanillaIntensity, DARK_VISION_INTENSITY);
    }

    public static long blackoutExpiry(long gameTime) {
        return gameTime + BLACKOUT_TICKS;
    }

    /**
     * Whether a synced expiry still describes this blackout.
     *
     * <p>The upper bound matters because the timestamp belongs to the helmet and a world's game time can differ
     * from the one in which that helmet was hit. Treating any future timestamp as active could revive a stale
     * blackout after a clock moved backwards; accepting only this one-and-a-half-second window keeps the item data
     * harmless without a cleanup listener.
     */
    public static boolean blackoutActive(long expiry, long gameTime) {
        if (expiry <= gameTime) {
            return false;
        }
        return expiry - gameTime <= BLACKOUT_TICKS;
    }
}
