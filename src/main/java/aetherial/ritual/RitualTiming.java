package aetherial.ritual;

import aetherial.enchant.EnchantmentProfile;

/** Frozen timing for work and its visual return; importance belongs to the chosen power, not its carrier. */
public enum RitualTiming {
    STANDARD(24, 8, 4, 16),
    AETHERIAL(72, 18, 6, 32),
    OVER_LEVEL(100, 22, 8, 36),
    CORE(160, 30, 10, 40),
    UTILITY(60, 18, 6, 32);

    private final int workTicks;
    private final int infusionTicks;
    private final int sealTicks;
    private final int returnTicks;

    RitualTiming(int workTicks, int infusionTicks, int sealTicks, int returnTicks) {
        this.workTicks = workTicks;
        this.infusionTicks = infusionTicks;
        this.sealTicks = sealTicks;
        this.returnTicks = returnTicks;
    }

    public static RitualTiming forEnchantment(String namespace, String path, int level, int ordinaryMaximum) {
        if (EnchantmentProfile.isCore(namespace, path)) return CORE;
        if (level > ordinaryMaximum) return OVER_LEVEL;
        return EnchantmentProfile.isAetherial(namespace, path) ? AETHERIAL : STANDARD;
    }

    public static RitualTiming forKind(RitualKind kind) {
        return switch (kind) {
            case REPAIR -> UTILITY;
            case OVER_CAP_EXTRACTION -> OVER_LEVEL;
            default -> STANDARD;
        };
    }

    public RitualTiming longer(RitualTiming other) {
        return other.workTicks > this.workTicks ? other : this;
    }

    public int workTicks() { return this.workTicks; }
    public int infusionTicks() { return this.infusionTicks; }
    public int sealTicks() { return this.sealTicks; }
    public int returnTicks() { return this.returnTicks; }
    public int endingTicks() { return this.infusionTicks + this.sealTicks + this.returnTicks; }
    public int totalTicks() { return this.workTicks + this.endingTicks(); }

    public boolean isCheckpoint(long elapsed) {
        return elapsed >= 0 && (elapsed % RitualKind.CHECK_INTERVAL == 0 || this.isFinished(elapsed));
    }

    public boolean isFinished(long elapsed) {
        return elapsed >= this.workTicks;
    }

    public float progress(double elapsed) {
        return (float) Math.clamp(elapsed / this.workTicks, 0, 1);
    }
}
