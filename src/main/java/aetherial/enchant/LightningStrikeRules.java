package aetherial.enchant;

/** Game-free timing for the attacker-wide Lightning Strike cooldown. */
public final class LightningStrikeRules {
    public static final long COOLDOWN_TICKS = 5L * 20L;

    private LightningStrikeRules() {}

    public static boolean ready(long now, long previousStrike) {
        // A test or server clock can move backward. Treat that as a new timeline instead of locking the
        // attacker out until the old timestamp is reached again.
        return now < previousStrike || now - previousStrike >= COOLDOWN_TICKS;
    }
}
