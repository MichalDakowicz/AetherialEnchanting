package aetherial.enchant;

/** The chance and shared movement/attack slowdown for Stagger's three levels. */
public final class StaggerRules {
    public static final int DURATION_TICKS = 60;

    private StaggerRules() {}

    public static double chance(int level) {
        return switch (level) {
            case 1 -> 0.15;
            case 2 -> 0.25;
            case 3 -> 0.35;
            default -> 0.0;
        };
    }

    public static double slow(int level) {
        return switch (level) {
            case 1 -> 0.25;
            case 2 -> 0.40;
            case 3 -> 0.55;
            default -> 0.0;
        };
    }

    /** A hold tick leaves the attack cooldown unchanged while the rest of the goal continues normally. */
    public static boolean hold(long elapsedTicks, double slow) {
        if (elapsedTicks < 0 || elapsedTicks >= DURATION_TICKS || slow <= 0.0) {
            return false;
        }
        int advancePercent = (int) Math.round(100.0 * (1.0 - Math.clamp(slow, 0.0, 1.0)));
        return (elapsedTicks + 1) * advancePercent / 100 == elapsedTicks * advancePercent / 100;
    }

    /** Goals updated every other world tick must sample their own clock to avoid doubling a 25% slowdown. */
    public static boolean hold(long elapsedTicks, double slow, int tickInterval) {
        return elapsedTicks >= 0 && elapsedTicks < DURATION_TICKS
            && hold(elapsedTicks / Math.max(1, tickInterval), slow);
    }

    /**
     * Brain melee stores an expiry rather than ticking an integer. Count exactly how many future attack
     * ticks are held, with the current phase and the 60-tick effect boundary both respected. Once the
     * effect ends, the remaining cooldown advances at vanilla speed.
     */
    public static long adjustedCooldown(long ordinaryTicks, long appliedAt, long now, double slow) {
        if (ordinaryTicks <= 0 || slow <= 0.0) {
            return ordinaryTicks;
        }
        long advanced = 0;
        long elapsed = 0;
        while (advanced < ordinaryTicks && now + elapsed + 1 - appliedAt < DURATION_TICKS) {
            elapsed++;
            if (!hold(now + elapsed - appliedAt, slow)) advanced++;
        }
        return elapsed + ordinaryTicks - advanced;
    }
}
