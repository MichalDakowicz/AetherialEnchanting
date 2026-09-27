package aetherial.enchant;

public final class PullbackShotContext {
    private static final ThreadLocal<Float> DAMAGE_SCALE = ThreadLocal.withInitial(() -> 1.0F);

    private PullbackShotContext() {}

    public static void duringShot(float scale, Runnable shot) {
        float previous = DAMAGE_SCALE.get();
        DAMAGE_SCALE.set(scale);
        try {
            shot.run();
        } finally {
            DAMAGE_SCALE.set(previous);
        }
    }

    public static float damageScale() {
        return DAMAGE_SCALE.get();
    }
}
