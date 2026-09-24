package aetherial.enchant;

/** The small amount of shared timing and level logic behind Vision's client-rendered sight. */
public final class VisionSight {
    /** Level II is the first level that adds dark vision; level I only changes underwater fog. */
    public static final int DARK_VISION_LEVEL = 2;

    /** Three seconds at the game's fixed 20 ticks per second. */
    public static final long BLACKOUT_TICKS = 60L;

    private VisionSight() {}

    public static boolean hasDarkVision(int level) {
        return level >= DARK_VISION_LEVEL;
    }

    public static long blackoutExpiry(long gameTime) {
        return gameTime + BLACKOUT_TICKS;
    }

    /**
     * Whether a synced expiry still describes this blackout.
     *
     * <p>The upper bound matters because the timestamp belongs to the helmet and a world's game time can differ
     * from the one in which that helmet was hit. Treating any future timestamp as active could revive a stale
     * blackout after a clock moved backwards; accepting only this one three-second window keeps the item data
     * harmless without a cleanup listener.
     */
    public static boolean blackoutActive(long expiry, long gameTime) {
        if (expiry <= gameTime) {
            return false;
        }
        return expiry - gameTime <= BLACKOUT_TICKS;
    }
}
