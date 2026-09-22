package aetherial.essence;

import java.util.Optional;

/**
 * A player's essence bank, as one number and the arithmetic over it.
 *
 * <p>Essence is section 10's <b>upkeep</b> resource, and the section is built around one distinction that is
 * easy to lose: tomes are a one-time cost that gates progression, essence is recurring and must therefore never
 * dead-end. It pays for integrity refills and for extraction.
 *
 * <p><b>It is a per-player bank, not an item and not a per-altar tank</b>, which is the resolution section 10
 * records for a genuine contradiction in the earlier design — essence was to be GUI-stored <i>and</i>
 * collectable before any altar existed, and those cannot both be true of something an altar holds. Where that
 * bank actually lives is {@code AeAttachments}; this class is only the number and the rules over it.
 *
 * <p><b>Spending is all-or-nothing, and that is the one place this deliberately disagrees with
 * {@code Integrity}.</b> Integrity is a pool that drains, so spending more than is left stops at zero and the
 * caller is told how much it got. Essence is a <i>price</i>: a ritual the player cannot afford is a ritual that
 * does not happen, and a partial payment would leave the altar to decide what half a ritual means. So
 * {@link #spend} refuses rather than clamps, and hands back nothing at all when it does.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule, and free of
 * {@code com.mojang.serialization} too — the test classpath carries neither, so a codec field here would make
 * this class unloadable in a unit test. The codecs live in {@code AeAttachments}, beside the registration that
 * is their only consumer. The same reasoning is written out on {@code Integrity}.
 */
public record Essence(int amount) {
    /** What a player who has never earned any has. Also what the attachment defaults to. */
    public static final Essence EMPTY = new Essence(0);

    /**
     * Clamps rather than rejects. These values come off disk and out of commands, so a bank written by an
     * operator or left behind by an older version of a rule should behave sensibly rather than throw while
     * something is trying to draw it.
     */
    public Essence {
        amount = Math.max(0, amount);
    }

    /**
     * Banks {@code gained} more, saturating rather than overflowing.
     *
     * <p><b>There is no cap, and the saturation is not one.</b> Section 10 gives essence no ceiling and
     * inventing one here would answer an open design question silently, so the only limit is the one the type
     * imposes. Saturating at {@link Integer#MAX_VALUE} is what keeps that limit from being catastrophic: plain
     * {@code +} wraps to a negative, the compact constructor above would then clamp it to zero, and a player
     * whose bank quietly emptied itself would have no way to tell what happened. A bank that stops growing is a
     * bug someone reports; a bank that empties is one they quit over.
     */
    public Essence gain(int gained) {
        if (gained <= 0) {
            return this;
        }
        int room = Integer.MAX_VALUE - this.amount;
        return new Essence(this.amount + Math.min(gained, room));
    }

    /** Whether {@code cost} can be paid in full. The question every ritual's gate asks before it commits. */
    public boolean canAfford(int cost) {
        return cost <= 0 || this.amount >= cost;
    }

    /**
     * Pays {@code cost} in full, or refuses.
     *
     * <p>Empty means the player could not afford it and <b>nothing was taken</b> — see the class javadoc for
     * why this refuses where {@code Integrity.spend} clamps. A caller that ignores the emptiness performs a
     * free ritual rather than an underpaid one, which is the failure mode worth making impossible to reach by
     * accident, and is why this returns an {@link Optional} rather than a new balance and a boolean beside it.
     *
     * <p>A non-positive cost is free and succeeds, so a caller need not special-case an operation whose price
     * has not been decided yet — and several have not: the cost curve is still-open 28.
     */
    public Optional<Essence> spend(int cost) {
        if (!this.canAfford(cost)) {
            return Optional.empty();
        }
        return Optional.of(new Essence(this.amount - Math.max(0, cost)));
    }

    /** Nothing banked. What a new player has, and what the altar's panel reads as an empty figure. */
    public boolean isEmpty() {
        return this.amount <= 0;
    }
}
