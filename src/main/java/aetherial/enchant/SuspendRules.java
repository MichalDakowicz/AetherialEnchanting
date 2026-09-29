package aetherial.enchant;

/**
 * Suspend's numbers, and the one thing it has to remember between ticks.
 *
 * <p>Game-free on purpose: the thresholds, the cap and above all the level II grace window are the parts a
 * falling mock player tests badly, because a one-tick error in a countdown shows up as a velocity that is off by
 * one gravity step three frames later. Here each transition is a line in a unit test.
 *
 * <p><b>The draw thresholds reuse {@link PullbackPower#FULL_DRAW_TICKS}</b> rather than a second literal 20, so
 * "fully drawn" means the same tick for Suspend, Pullback's overdraw and vanilla's critical arrow. Pullback's
 * overdraw past it still counts as fully drawn: there is no upper bound, because an archer holding a Pullback
 * bow at full stretch would otherwise drop out of the air for drawing harder.
 */
public final class SuspendRules {
    /**
     * Two levels, settled with the user. A component-edited level above it behaves as II: Suspend has no over-cap
     * ceiling, and the extras of II are switches rather than magnitudes, so there is nothing a III could scale.
     */
    public static final int MAX_LEVEL = 2;

    /**
     * The fastest descent Suspend allows, in blocks per tick — the user's "slow falling pace".
     *
     * <p>A cap rather than a reduced gravity, and that is what the user chose over vanilla's Slow Falling
     * effect: the effect lowers gravity to 0.01 and resets the fall distance every tick, which is fall-damage
     * immunity. Suspend is slow fall only, so the descent is limited and the distance still counts in full.
     * It is four times the server's floating-kick threshold ({@code -0.03125} per packet), so a capped fall
     * never reads as hovering.
     */
    public static final double FALL_CAP = 0.125;

    /** Level II's cap outlives the draw by one second at the game's fixed 20 ticks per second. */
    public static final int GRACE_TICKS = 20;

    /**
     * Level II's air acceleration while fully drawn.
     *
     * <p>Applied to the player's air speed, <b>on top of</b> vanilla's bow-draw input cut (the bow's
     * {@code use_effects} speed multiplier, 0.2), for about 30% of ordinary air control. The alternative was to
     * lift the cut while airborne and fully drawn, for 150% — the user chose the milder one: steering a drift,
     * not strafing while aiming.
     */
    public static final float AIR_CONTROL_MULTIPLIER = 1.5F;

    private SuspendRules() {}

    /** Levels above II behave as II; a negative level, which only a broken component can hold, as none. */
    public static int effectiveLevel(int level) {
        return Math.clamp(level, 0, MAX_LEVEL);
    }

    /** The draw at which the cap starts: full draw at I, half of it at II. */
    public static int drawThreshold(int level) {
        return switch (effectiveLevel(level)) {
            case 0 -> Integer.MAX_VALUE;
            case 1 -> PullbackPower.FULL_DRAW_TICKS;
            default -> PullbackPower.FULL_DRAW_TICKS / 2;
        };
    }

    /** Whether a bow held this long caps the fall by itself, before the body's own state is asked. */
    public static boolean drawSuspends(int level, int drawTicks) {
        return effectiveLevel(level) > 0 && drawTicks >= drawThreshold(level);
    }

    /**
     * Level II's air control, which needs a <b>full</b> draw even though its cap starts at half: the two extras
     * were chosen separately and the half-draw one was only ever about the fall.
     */
    public static boolean drawSteers(int level, int drawTicks) {
        return effectiveLevel(level) >= MAX_LEVEL && drawTicks >= PullbackPower.FULL_DRAW_TICKS;
    }

    /** Downward speed limited to the cap; upward speed, and a descent already slower, untouched. */
    public static double capFall(double verticalSpeed) {
        return Math.max(verticalSpeed, -FALL_CAP);
    }

    /**
     * One movement tick.
     *
     * <p>{@code airborne} is the body's half of the rule: off the ground and in none of the states with vertical
     * physics of their own (flight, gliding, riding, fluids, climbables, levitation). The draw is the bow's half.
     * Suspend is on when both agree, or when level II's grace is running and the body is still airborne.
     *
     * <p><b>The grace starts only from a draw that was actually suspending when it ended</b> — released,
     * cancelled or swapped away all end it the same way, since each leaves the player not drawing a bow. That is
     * what {@code armed} records: it is set on every tick a level II draw is holding the cap, and cleared on
     * every tick it is not. A bow drawn on the ground and loosed on the ground arms nothing, so stepping off a
     * ledge afterwards is an ordinary fall.
     *
     * <p><b>Anything that interrupts the cap also ends the grace</b>, and for good: landing is the case the user
     * named, and the others (water, an elytra, a ladder, a mount, levitation) are the same kind of interruption.
     * The alternative was to let the second keep counting and resume the cap after, say, a pass through a
     * waterfall; a grace that switches back on after the fall it belonged to was over is harder to read than
     * one that simply ends.
     *
     * <p>A new draw that has not reached its threshold does not touch a running grace — it neither extends nor
     * ends it — so a quick re-draw after a shot keeps the slow fall it already had and no more.
     */
    public static State step(State previous, int level, int drawTicks, boolean airborne) {
        if (drawSuspends(level, drawTicks)) {
            if (!airborne) {
                return State.IDLE;
            }
            return new State(effectiveLevel(level) >= MAX_LEVEL, 0, true, drawSteers(level, drawTicks));
        }

        int grace = previous.armed() ? GRACE_TICKS : previous.grace();
        if (!airborne || grace == 0) {
            return State.IDLE;
        }
        return new State(false, grace - 1, true, false);
    }

    /**
     * What the last movement tick decided, and what it leaves for the next.
     *
     * <p>{@code capped} and {@code airControl} are this tick's verdicts, read again at the end of the same
     * travel and by the air-speed hook inside it, so all three places agree on one decision. {@code armed} and
     * {@code grace} carry over: a level II draw was suspending on the last tick, and how many grace ticks remain
     * after the one that decided this state.
     */
    public record State(boolean armed, int grace, boolean capped, boolean airControl) {
        public static final State IDLE = new State(false, 0, false, false);

        public State {
            if (grace < 0 || grace >= GRACE_TICKS || (armed && grace != 0)
                || ((armed || grace > 0 || airControl) && !capped)) {
                throw new IllegalArgumentException("invalid Suspend state");
            }
        }
    }
}
