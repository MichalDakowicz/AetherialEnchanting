package aetherial.structure;

import java.util.function.Supplier;

/**
 * Holds one computed value and decides when it has to be computed again.
 *
 * <p>Exists for {@link AltarScan}, whose own javadoc has carried a warning since it was written: a cube of
 * {@code (2·RADIUS+1)³} positions, each with a line walk behind it, is not something that may run per tick.
 * Section 2 of the spec requires the aggregate to be cached; this is the cache, and it is a separate class from
 * the block entity that owns it because <b>the rule for when a cached thing has gone off is exactly the kind of
 * thing that is wrong by one and never noticed</b>.
 *
 * <h2>Why an age rather than only an invalidation signal</h2>
 *
 * <p>Section 2 says the aggregate is "invalidated by block updates inside the radius". <b>That cannot be done
 * completely at 26.2</b>, and the gap is not small. NeoForge publishes {@code BreakBlockEvent},
 * {@code BlockEvent.EntityPlaceEvent}, {@code PistonEvent} and {@code ExplosionEvent} — but there is no hook on
 * {@code Level.setBlock} itself, so a block changed by a command, by a falling block landing, by another mod's
 * builder, or by any of the dozen vanilla paths that do not go through a player would leave the cache
 * confidently wrong with nothing to correct it. A structure that silently counts a brazier somebody removed an
 * hour ago is worse than one that takes a moment to notice.
 *
 * <p>So staleness is bounded by <b>time</b>, which nothing can bypass, and {@link #invalidate()} exists on top
 * of it for the callers that do know something changed and want the room to react at once. The age is the
 * correctness guarantee; the signal is only responsiveness. Doing it the other way round — trusting the signal
 * and treating time as a backstop — is the arrangement that looks identical until the day it is wrong.
 *
 * <p><b>Time going backwards forces a recompute.</b> Game time is not monotonic: {@code /time set} moves it,
 * and a value stamped in the future would otherwise be treated as fresh forever. This is the one branch here
 * that no ordinary play would ever reach and the one most likely to be left out.
 *
 * <p>Game-free and unit-tested, per the workspace rule. It stores whatever it is given and compares two longs.
 *
 * @param <T> what is being cached. {@link RoomSurvey}, in this mod.
 */
public final class SurveyCache<T> {
    /**
     * How long a survey may be trusted, in ticks. Two seconds.
     *
     * <p>Provisional, and the only number here. It is a trade between two costs that are both real: too long
     * and a player rearranging their room watches the panel lie to them, too short and a survey is a scan every
     * time anything asks. Two seconds is under the threshold at which a person rebuilding a wall would call the
     * feedback broken, and it means the worst case — somebody holding the altar GUI open and doing nothing — is
     * one scan every forty ticks rather than one every tick.
     */
    public static final long MAX_AGE_TICKS = 40L;

    private final long maxAgeTicks;

    private T value;

    private long takenAt;

    /** Separate from {@code value == null} so that a legitimately null computed value is still cacheable. */
    private boolean held;

    public SurveyCache() {
        this(MAX_AGE_TICKS);
    }

    /** Takes the age so a test can state one rather than depend on the constant above staying what it is. */
    public SurveyCache(long maxAgeTicks) {
        this.maxAgeTicks = maxAgeTicks;
    }

    /**
     * The cached value, recomputing through {@code compute} first if it has gone off.
     *
     * <p>The supplier is called <b>at most once</b> per call and not at all in the common case. It is passed in
     * rather than held as a field so that this class never has to know what a survey is or what it needs to
     * take one.
     *
     * @param now the current game tick.
     */
    public T get(long now, Supplier<T> compute) {
        if (!this.isFresh(now)) {
            this.value = compute.get();
            this.takenAt = now;
            this.held = true;
        }
        return this.value;
    }

    /**
     * Whether a value is held and still within its age at {@code now}.
     *
     * <p>Public because "would asking cost a scan" is a question a caller may reasonably want to ask without
     * paying for the answer — a renderer drawing tethers every frame should be able to skip a frame rather than
     * force a recompute.
     */
    public boolean isFresh(long now) {
        if (!this.held) {
            return false;
        }

        // Backwards as well as forwards. A negative age means the clock moved under us, and the one thing that
        // must not happen is for that value to be treated as fresh until the clock catches up again.
        long age = now - this.takenAt;
        return age >= 0L && age < this.maxAgeTicks;
    }

    /**
     * Throws the held value away, so the next {@link #get} recomputes.
     *
     * <p>For a caller that knows the room changed. Nothing in the mod calls this yet — the surfaces that will
     * want it, the GUI panel and the in-world tethers of section 2, do not exist — and it is here rather than
     * added later because the age above is deliberately not tight enough to serve them on its own.
     */
    public void invalidate() {
        this.held = false;
        this.value = null;
    }
}
