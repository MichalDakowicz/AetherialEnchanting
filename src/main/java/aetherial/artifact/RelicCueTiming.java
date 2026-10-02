package aetherial.artifact;

/** Timing rules stay independent of client and world APIs so the audible cue cannot spam. */
public final class RelicCueTiming {
    public static final int APPROACH_COOLDOWN = 20 * 20;
    public static final int SECOND_NOTE_DELAY = 5;
    public static final double APPROACH_RADIUS = 6.0;

    private RelicCueTiming() {}

    public static boolean startDoubleChime(boolean near, boolean wasNear, boolean claimed,
                                           long now, long nextAllowed) {
        return near && !wasNear && !claimed && now >= nextAllowed;
    }

    public static boolean playSecondNote(boolean claimed, long now, long scheduled) {
        return !claimed && scheduled >= 0 && now >= scheduled;
    }
}
