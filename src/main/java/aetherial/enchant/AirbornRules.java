package aetherial.enchant;

/** Flight-time budget, independent of Minecraft so releasing crouch cannot silently recharge it. */
public final class AirbornRules {
    public record State(long until, boolean used, boolean crouched) {
        public static final State IDLE = new State(0, false, false);

        public boolean hovering(long now) {
            return this.until > now;
        }
    }

    private AirbornRules() {}

    public static int duration(int level) {
        return 40 * Math.clamp(level - 1, 0, 3);
    }

    public static State step(State previous, int level, long now, boolean grounded,
                             boolean eligible, boolean crouched) {
        if (grounded) return new State(0, false, crouched);
        if (eligible && crouched && !previous.crouched() && !previous.used() && duration(level) > 0) {
            return new State(now + duration(level), true, true);
        }
        long until = eligible && crouched && level > 1 && previous.hovering(now) ? previous.until() : 0;
        return new State(until, previous.used(), crouched);
    }

    public static double brake(double velocity) {
        return Math.abs(velocity) < 0.01 ? 0 : velocity * 0.5;
    }
}
