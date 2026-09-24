package aetherial.essence;

/**
 * Essence that lush caves give up: a place that looks magical should be a little magical.
 *
 * <p>Two sources, both the user's (2026-09-24), and both paid as motes on the ground like every other essence:
 *
 * <ul>
 *   <li><b>The cave's plants</b> — picking glow berries, and breaking an azalea, a flowering azalea or a spore
 *       blossom — <b>sometimes</b> scatter a few motes.
 *   <li><b>Loose motes drift in the air</b> near a player standing in a lush cave, now and then.
 * </ul>
 *
 * <p><b>Every number here is provisional</b> and this is their one home, as {@link EssenceGain} is for kills.
 * They were picked small on purpose: section 10 makes kills the renewable floor, and a biome that out-earned
 * fighting would turn a decoration into a farm. A harvest pays a little more than a chicken; the air pays
 * roughly one mote a minute to someone who stays.
 *
 * <p>Game-free, so the arithmetic unit-tests without a world; {@code AeCaveEssence} takes the rolls.
 */
public final class CaveEssence {
    /** How often a harvest pays at all. */
    public static final double HARVEST_CHANCE = 0.15;

    /** What a harvest that pays is worth. */
    public static final int HARVEST_POINTS = 2;

    /** How often a player in a lush cave is considered for a loose mote. Ten seconds. */
    public static final int AMBIENT_INTERVAL_TICKS = 200;

    /** How often a consideration actually produces one. */
    public static final double AMBIENT_CHANCE = 0.15;

    /** The smallest and largest loose mote. */
    public static final int AMBIENT_MIN = 1;

    public static final int AMBIENT_MAX = 3;

    /** How far from the player a loose mote may appear, in blocks, and how near it may not. */
    public static final int AMBIENT_RADIUS = 6;

    public static final int AMBIENT_MIN_DISTANCE = 2;

    private CaveEssence() {}

    /** What one harvest scatters, given a roll in {@code [0, 1)}. Zero most of the time. */
    public static int forHarvest(double roll) {
        return roll < HARVEST_CHANCE ? HARVEST_POINTS : 0;
    }

    /**
     * Whether this tick is one on which this player is considered.
     *
     * <p>Staggered by the player's entity id rather than on the one global tick, so a server full of players in
     * one cave does not spawn every mote in the same tick.
     */
    public static boolean isAmbientTick(long gameTime, int playerId) {
        return Math.floorMod(gameTime + playerId, AMBIENT_INTERVAL_TICKS) == 0;
    }

    /** What one consideration spawns: nothing most of the time, else a size from the second roll. */
    public static int forAmbient(double chanceRoll, double sizeRoll) {
        if (chanceRoll >= AMBIENT_CHANCE) {
            return 0;
        }
        int span = AMBIENT_MAX - AMBIENT_MIN + 1;
        return AMBIENT_MIN + Math.min(span - 1, (int) (Math.max(0.0, sizeRoll) * span));
    }
}
