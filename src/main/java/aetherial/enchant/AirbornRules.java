package aetherial.enchant;

/** Flight-time budget and recharge deadline, independent of Minecraft and of whether a landing tick was seen. */
public final class AirbornRules {
    public static final int COOLDOWN_TICKS = 5 * 20;

    public record State(long until, long readyAt, boolean crouched) {
        public static final State IDLE = new State(0, 0, false);

        public boolean hovering(long now) {
            return this.until > now;
        }

        /** The signed deadline carries the unsafe-exit mark through the existing synced state codec. */
        public boolean unsafeExit() {
            return this.readyAt < 0;
        }
    }

    private AirbornRules() {}

    public static int duration(int level) {
        return 40 * Math.clamp(level - 1, 0, 3);
    }

    public static State step(State previous, int level, long now, boolean grounded,
                             boolean eligible, boolean crouched) {
        long readyAt = Math.abs(previous.readyAt());
        if (previous.until() > 0) {
            if (!previous.hovering(now)) {
                // Count from the actual expiry, even if a player did not simulate movement at that instant.
                readyAt = previous.until() + COOLDOWN_TICKS;
            } else if (grounded || !eligible || !crouched || duration(level) == 0) {
                readyAt = now + COOLDOWN_TICKS;
            } else {
                return new State(previous.until(), previous.readyAt(), true);
            }
        }
        if (!grounded && eligible && crouched && !previous.crouched() && now >= readyAt && duration(level) > 0) {
            long until = now + duration(level);
            return new State(until, until + COOLDOWN_TICKS, true);
        }
        return new State(0, readyAt, crouched);
    }

    /** Backlash starts the hover but cuts its remaining budget in half. */
    public static State backlashed(State started, long now) {
        long until = now + Math.max(1, (started.until() - now) / 2);
        return new State(until, -(until + COOLDOWN_TICKS), started.crouched());
    }

    public static double brake(double velocity) {
        return Math.abs(velocity) < 0.01 ? 0 : velocity * 0.5;
    }
}
