package aetherial.enchant;

import java.util.List;
import net.minecraft.world.entity.Entity;

/**
 * Whether Stasis has already backlashed on this hit, carried from the roll to the moment it would have saved.
 *
 * <p>The same gap as {@link AeThornsSuppression}'s, for the same reason, across a different pair of events.
 * The backlash is rolled on {@code LivingIncomingDamageEvent}, which fires before armour and effects have
 * taken their share; Stasis has to decide on {@code LivingDamageEvent.Pre}, after them, because "a hit that
 * would otherwise be fatal" is a question about the damage that will actually land. A player in full diamond
 * would burn integrity on hits their armour was going to absorb if it were judged any earlier.
 *
 * <p>So the roll cannot refuse the save directly — it happens too early to know whether there is a save to
 * refuse — and it leaves word instead. {@link SuppressionWindow} was written generic for one consumer and
 * turns out to have two; this is the second, and nothing about it needed changing.
 *
 * <p><b>Keyed by victim and tick, armed on every hit.</b> Both rules are the window's and both matter here
 * too: a doubled hit can kill somebody else in the same tick, and a failure left behind would deny a save on
 * a later hit that never backlashed at all.
 */
public final class AeStasisFailure {
    /**
     * A marker, not a value — the window stores tokens and there is only one thing to say.
     *
     * <p>Not keyed per armour piece, unlike the thorns window. Section 9's row is that Stasis <i>fails</i> and
     * the hit lands doubled, and the hit is one event: a player wearing two pieces does not get to have the
     * second one quietly succeed on a hit the first one failed on. Being explicit about that is the point of
     * the singleton rather than a list of pieces.
     */
    private enum Failed { THIS_HIT }

    private static final SuppressionWindow<Failed> WINDOW = new SuppressionWindow<>();

    private AeStasisFailure() {}

    /** Records whether Stasis backlashed on this hit. Called for every incoming hit, failed or not. */
    public static void arm(Entity victim, long tick, boolean failed) {
        WINDOW.arm(victim.getId(), tick, failed ? List.of(Failed.THIS_HIT) : List.of());
    }

    /** Whether Stasis has already turned on this wearer for this hit, and so must not also save them. */
    public static boolean failedThisHit(Entity victim, long tick) {
        return WINDOW.suppresses(victim.getId(), tick, token -> true);
    }
}
