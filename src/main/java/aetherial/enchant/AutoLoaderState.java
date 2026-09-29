package aetherial.enchant;

/** Stage one is the second shot; stage two is level II's third shot. Zero ticks means charged. */
public record AutoLoaderState(int ticksRemaining, int stage) {
    public AutoLoaderState {
        if (ticksRemaining < 0 || stage < 1 || stage > 2) {
            throw new IllegalArgumentException("invalid automatic reload state");
        }
    }

    public AutoLoaderState tick() {
        return new AutoLoaderState(Math.max(0, this.ticksRemaining - 1), this.stage);
    }

    public static int duration(int manualTicks, int level) {
        if (manualTicks <= 0 || level < 1 || level > 2) {
            throw new IllegalArgumentException("invalid automatic reload duration");
        }
        return (manualTicks * (level == 1 ? 3 : 5) + (level == 1 ? 1 : 3)) / (level == 1 ? 2 : 4);
    }
}
