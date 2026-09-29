package aetherial.enchant;

import java.util.UUID;

/** Arrow's one launch-time target. UUID survives saves; entity id only helps its shooter's client render. */
public record AimAssistLock(UUID target, int targetId, int level) {
    public static final AimAssistLock EMPTY = new AimAssistLock(new UUID(0L, 0L), -1, 0);

    public boolean active() {
        return this.level > 0;
    }

    public AimAssistLock withTargetId(int id) {
        return new AimAssistLock(this.target, id, this.level);
    }
}
