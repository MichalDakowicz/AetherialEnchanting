package aetherial.enchant;

/** Saved per arrow so a miss gets exactly one return roll. */
public record RecallState(int level, boolean hitLiving, boolean attempted) {
    public RecallState {
        if (level < 1 || level > 3) {
            throw new IllegalArgumentException("invalid Recall level");
        }
    }

    public RecallState withHitLiving() {
        return new RecallState(level, true, attempted);
    }

    public RecallState withAttempted() {
        return new RecallState(level, hitLiving, true);
    }
}
