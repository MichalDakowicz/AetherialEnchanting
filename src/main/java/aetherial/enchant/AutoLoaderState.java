package aetherial.enchant;

/**
 * Stage one is the second shot; stage two is level II's third shot. Zero ticks means the countdown is done: the
 * chain's own arrow is in the crossbow, or it is waiting for one to draw. The stage has to outlive that load until
 * the shot, because the shot is what reads it to know the chain has been spent.
 */
public record AutoLoaderState(int ticksRemaining, int stage) {
    public AutoLoaderState {
        if (ticksRemaining < 0 || stage < 1 || stage > 2) {
            throw new IllegalArgumentException("invalid automatic reload state");
        }
    }

    public AutoLoaderState tick() {
        return new AutoLoaderState(Math.max(0, this.ticksRemaining - 1), this.stage);
    }

    /**
     * The countdown a shot leaves behind, or {@code null} when that shot spent the chain. {@code prior} is what the
     * shot's own load left on the crossbow, and {@code null} only for a shot nothing automatic loaded — which is
     * why losing it before the shot made every automatic shot look like the first of a new chain.
     */
    public static AutoLoaderState afterShot(AutoLoaderState prior, int level, int ticks) {
        int next = prior == null ? 1 : prior.stage + 1;
        return next > level ? null : new AutoLoaderState(ticks, next);
    }

    /**
     * Whether this state stays on a crossbow that is already charged. A finished countdown means the charge is the
     * chain's own and the stage must wait for its shot; time still left means something else loaded the crossbow,
     * and that load starts a new chain instead.
     */
    public boolean survivesCharge() {
        return this.ticksRemaining == 0;
    }

    public static int duration(int manualTicks, int level) {
        if (manualTicks <= 0 || level < 1 || level > 2) {
            throw new IllegalArgumentException("invalid automatic reload duration");
        }
        return (manualTicks * (level == 1 ? 3 : 5) + (level == 1 ? 1 : 3)) / (level == 1 ? 2 : 4);
    }
}
