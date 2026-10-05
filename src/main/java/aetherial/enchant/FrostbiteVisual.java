package aetherial.enchant;

/** Transient world-clock snapshot: late viewers see the same buildup rather than starting a new fade. */
public record FrostbiteVisual(long startedAt, long slowUntil, long freezeUntil) {
    public static final FrostbiteVisual EMPTY = new FrostbiteVisual(0, 0, 0);

    public float coverage(double now) {
        if (now < this.freezeUntil) return 1.0F;
        if (now < this.startedAt || now >= this.slowUntil) return 0.0F;
        // Partial ice belongs to the slow; opaque ice identifies the mechanically frozen state. Half the
        // slow window builds the coating, leaving time to read its maximum before the effect expires.
        double buildup = Math.max(1.0, (this.slowUntil - this.startedAt) * 0.5);
        return (float) (0.85 * Math.clamp((now - this.startedAt) / buildup, 0.0, 1.0));
    }
}
