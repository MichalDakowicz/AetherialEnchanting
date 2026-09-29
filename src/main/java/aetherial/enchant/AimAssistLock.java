package aetherial.enchant;

import java.util.UUID;

/** Arrow's one launch-time target and one-way ballistic handoff. */
public record AimAssistLock(UUID target, int targetId, int level, boolean coasting) {
    public static final AimAssistLock EMPTY = new AimAssistLock(new UUID(0L, 0L), -1, 0, false);

    public boolean active() {
        return this.level > 0;
    }

    public AimAssistLock withTargetId(int id) {
        return new AimAssistLock(this.target, id, this.level, this.coasting);
    }

    public AimAssistLock coast() {
        return new AimAssistLock(this.target, this.targetId, this.level, true);
    }
}
