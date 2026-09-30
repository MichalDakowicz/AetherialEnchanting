package aetherial.enchant;

/** Remaining redirects belong to the projectile chain, not each newly spawned arrow. */
public record RicochetState(int level, int remaining) {
    public RicochetState {
        if (level < 1 || level > 3 || remaining < 0 || remaining > level) {
            throw new IllegalArgumentException("invalid Ricochet state");
        }
    }

    public RicochetState bounced() {
        return new RicochetState(level, remaining - 1);
    }
}
