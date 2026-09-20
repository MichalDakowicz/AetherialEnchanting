package aetherial.integrity;

/**
 * The second pool an over-cap item carries, as a pair of numbers and the arithmetic over them.
 *
 * <p>Integrity is what backlash spends, and spending it is <b>never</b> spending durability. That separation is
 * the load-bearing decision of section 8 of the spec rather than a tidiness one: Mending and Unbreaking both
 * act on durability, so an integrity pool routed through durability would make the whole instability system
 * free the moment a player attaches Mending — and the mod is about the price of borrowed power. Routing around
 * Mending by construction was chosen over special-casing it, because a special case only has to be missed once.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule, and free of
 * {@code com.mojang.serialization} too — the test classpath carries neither (see the {@code fastutil} note in
 * {@code build.gradle}), so a {@code Codec} field here would make this class unloadable in a unit test. The
 * codecs therefore live in {@code AeDataComponents}, beside the registration that is their only consumer.
 *
 * <p><b>The maximum is stored on the item, not derived from it.</b> The alternative — compute the pool from
 * how much borrowed power the item carries — is tempting and was rejected for now, because the rule that would
 * do the computing is still-open question 22 and writing one here would answer it silently. Storing it also
 * means an item keeps the pool it was built with when that rule is later retuned, which is the reading a player
 * would expect of a thing they paid for.
 */
public record Integrity(int current, int max) {
    /**
     * Clamps rather than rejects, and the reason is where these values come from: an item's data component,
     * which survives across versions and can be written by a command, another mod, or a datapack that was
     * edited by hand. A stack that has been on a server since before a rule changed should behave sensibly,
     * not throw while something is trying to render it.
     */
    public Integrity {
        max = Math.max(0, max);
        current = Math.clamp(current, 0, max);
    }

    /** A fresh pool, full. What the altar writes when an item first earns one. */
    public static Integrity full(int max) {
        return new Integrity(max, max);
    }

    /**
     * Spends up to {@code amount} points, stopping at zero.
     *
     * <p>Stopping at zero rather than going negative is the spec's decision that an item at zero integrity is
     * hardly usable but never broken and never dormant (section 8). There is no debt to work off, so there is
     * nothing for a negative number to mean.
     */
    public Integrity spend(int amount) {
        return new Integrity(this.current - Math.max(0, amount), this.max);
    }

    /** Restores up to {@code amount} points, stopping at the maximum. */
    public Integrity refill(int amount) {
        return new Integrity(this.current + Math.max(0, amount), this.max);
    }

    /**
     * The same pool with a different maximum, keeping what is in it.
     *
     * <p>For the altar widening the pool as an item takes on more borrowed power. Kept rather than refilled on
     * purpose: widening the pool is not a repair, and an item that arrived here damaged leaves here damaged.
     */
    public Integrity withMax(int newMax) {
        return new Integrity(this.current, newMax);
    }

    /** How many points a full refill would restore. This is the number the altar charges essence against. */
    public int missing() {
        return this.max - this.current;
    }

    /** At zero, and therefore under whatever penalty the zero state carries. Says nothing about durability. */
    public boolean isDepleted() {
        return this.current <= 0;
    }

    public boolean isFull() {
        return this.current >= this.max;
    }

    /**
     * How many pixels of a {@code pixels}-wide bar are filled.
     *
     * <p>Here rather than in the renderer because of the rounding rule, which is a decision and not a detail:
     * a pool with anything left in it never rounds down to nothing. Vanilla's durability bar does round to
     * zero, and an item that looks broken but is not is a small lie a player only catches by hovering. The
     * inverse — an empty pool showing a pixel — would be the worse lie here, because zero integrity is the
     * state that carries a penalty, so it is checked first.
     */
    public int barWidth(int pixels) {
        if (this.isDepleted() || this.max <= 0 || pixels <= 0) {
            return 0;
        }
        return Math.clamp(Math.max(1, Math.round(pixels * this.fraction())), 1, pixels);
    }

    /**
     * How full the pool is, in {@code [0, 1]}, for the bar under the durability one.
     *
     * <p>A pool with no maximum reads as empty rather than as full. Either answer is defensible for a state
     * that should not exist; empty is the one that makes the bar visible, and a visible wrong bar gets reported
     * where an invisible one does not.
     */
    public float fraction() {
        return this.max <= 0 ? 0.0F : (float) this.current / (float) this.max;
    }
}
