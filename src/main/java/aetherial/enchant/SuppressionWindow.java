package aetherial.enchant;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * A decision taken during one hit, carried to the code that runs just after it.
 *
 * <p>Exists because a backlash and the vanilla effect it is supposed to replace are decided in two places the
 * game gives no way of joining. The roll happens on the incoming-damage event; the effect it must suppress
 * fires from a data-driven enchantment effect a few frames later in the same call stack, with no event, no
 * context object and no argument between them. Something has to remember the decision in the gap, and this is
 * the smallest shape that can do it without being wrong in a way that only shows up on a busy server.
 *
 * <p><b>Keyed by victim, not a single slot.</b> A single remembered decision would be correct until the
 * suppressed effect is one that hurts somebody — which is exactly what Thorns is. The retaliation damages the
 * attacker, that attacker may be another player, and hurting them runs the same listener again <i>inside</i>
 * the first victim's effect loop. With one slot that nested hit would wipe the decision half way through, and
 * the second piece of armour would retaliate when the first did not. A map keyed on the victim leaves the
 * outer decision alone, because the nested hit is a different victim.
 *
 * <p><b>Scoped to one tick, and the scope is enforced on read.</b> The decision is meant to live for the
 * length of one hit, and every ordinary path consumes it in the same tick it was armed. The paths that are not
 * ordinary — a hit cancelled after the roll, damage that never reached an attacker to retaliate against — leave
 * it behind, and a decision left behind is a suppression that lands on somebody else's hit. Rejecting a
 * different tick costs one comparison and makes that class of bug impossible rather than unlikely.
 *
 * <p><b>Server thread only.</b> No synchronisation, because every caller is a game-bus listener or an effect
 * running under one. A second thread reaching this would be a bug worth a crash rather than a lock.
 *
 * <p>Game-free, so the discipline above is unit-testable. The tokens are whatever the caller needs to tell one
 * suppressed thing from another; this class only stores them and hands them back to a predicate.
 */
public final class SuppressionWindow<T> {
    private record Armed<T>(long tick, List<T> tokens) {}

    private final Map<Integer, Armed<T>> byVictim = new HashMap<>();

    /**
     * Remembers, for the victim with this id, that these things are suppressed for the rest of this tick.
     *
     * <p><b>An empty list disarms rather than being ignored</b>, and callers are expected to call this on every
     * hit rather than only on the ones that decided something. That is the whole clearing discipline: two hits
     * on the same victim in the same tick would otherwise let the first one's decision leak into the second,
     * which the tick check cannot catch because the tick is the same.
     *
     * <p>Anything remembered for an earlier tick is dropped here. Nothing else prunes the map, and without this
     * a victim who backlashed once and never again would be remembered until the server stopped.
     */
    public void arm(int victimId, long tick, List<T> tokens) {
        this.byVictim.values().removeIf(armed -> armed.tick() != tick);

        if (tokens.isEmpty()) {
            this.byVictim.remove(victimId);
            return;
        }
        this.byVictim.put(victimId, new Armed<>(tick, List.copyOf(tokens)));
    }

    /**
     * Whether anything remembered for this victim on this tick matches.
     *
     * <p>Does not consume what it finds. One decision can suppress several things — a player can be wearing the
     * same enchantment on more than one piece — and a read that cleared the entry would suppress the first of
     * them and let the rest through.
     */
    public boolean suppresses(int victimId, long tick, Predicate<T> match) {
        Armed<T> armed = this.byVictim.get(victimId);
        if (armed == null) {
            return false;
        }
        if (armed.tick() != tick) {
            this.byVictim.remove(victimId);
            return false;
        }
        return armed.tokens().stream().anyMatch(match);
    }

    /** How many victims are currently remembered. For tests: the leak this class could have is countable. */
    public int armedVictims() {
        return this.byVictim.size();
    }
}
