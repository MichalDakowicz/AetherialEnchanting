package aetherial.enchant;

/** Clock wear is exact; daylight repairs, rather than letting weather turn a noon storm into night. */
public final class DuskCycle {
    public static final int INTERVAL = 20 * 20;
    private DuskCycle() {}

    public static boolean due(long gameTime) {
        return gameTime > 0 && gameTime % INTERVAL == 0;
    }

    public static boolean day(long clockTime) {
        return Math.floorMod(clockTime, 24000) < 12000;
    }
}
