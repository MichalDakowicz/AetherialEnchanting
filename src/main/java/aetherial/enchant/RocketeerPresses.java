package aetherial.enchant;

/** Count input edges rather than physical jumps, so a second tap can work before any movement occurs. */
public final class RocketeerPresses {
    public static final int WINDOW = 7;
    public record State(long firstAt) {
        public static final State IDLE = new State(Long.MIN_VALUE);
    }
    public record Result(State state, boolean doublePress) {}

    private RocketeerPresses() {}

    public static Result step(State previous, long now, boolean wasJumping, boolean jumping) {
        if (wasJumping || !jumping) return new Result(previous, false);
        boolean paired = !previous.equals(State.IDLE) && now >= previous.firstAt()
            && now - previous.firstAt() <= WINDOW;
        return new Result(paired ? State.IDLE : new State(now), paired);
    }
}
