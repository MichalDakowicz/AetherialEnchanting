package aetherial.enchant;

import java.util.Optional;
import java.util.UUID;

/** Remaining redirects belong to the projectile chain, not each newly spawned arrow. */
public record RicochetState(int level, int remaining, Optional<UUID> weaponId) {
    public RicochetState {
        if (level < 1 || level > 3 || remaining < 0 || remaining > level) {
            throw new IllegalArgumentException("invalid Ricochet state");
        }
        weaponId = java.util.Objects.requireNonNull(weaponId);
    }

    public RicochetState(int level, int remaining) {
        this(level, remaining, Optional.empty());
    }

    public RicochetState bounced() {
        return new RicochetState(level, remaining - 1, weaponId);
    }

    public RicochetState stopped() {
        return new RicochetState(level, 0, weaponId);
    }
}
