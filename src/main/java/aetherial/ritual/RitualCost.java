package aetherial.ritual;

/**
 * Everything one ritual costs, and how much of it is owed at a given moment of the ritual.
 *
 * <p><b>Paid in instalments across the animation</b> — the user's answer, 2026-09-24, over paying all at the
 * commit or all at the result. Interrupting a ritual refunds only the part not yet used, and this class is what
 * makes that true: {@link #owedBy} is the running total a ritual has had to pay by a given tick, so whatever was
 * still unpaid when the ritual stopped is exactly what was never taken.
 *
 * <p><b>That is why nothing refunds anything.</b> The alternative was to take the whole price at the commit and
 * hand back a remainder on interruption, which is a refund path — and a refund path is code that has to run on
 * every way a ritual can end early, including the ones nobody thought of: the altar unloaded with its chunk, the
 * server stopped, a mod removed the block. An instalment that was never taken cannot fail to come back. The
 * cost of the choice is that the player can run short <i>during</i> the ritual, which stops it like any other
 * interruption; see {@link RitualInterruption#CANNOT_PAY}.
 *
 * <p>Six currencies, because a ritual can spend all of them: the player's essence and experience points, and the
 * four reagents an inscription draws off its pedestals. Blank books and library copies are <b>not</b> in here.
 * They are not spent, they become the result, so they move once, at the end, with the thing they carry.
 *
 * <p>Game-free, per the workspace rule, and unit-tested.
 */
public record RitualCost(int essence, int experience, int lapis, int amethyst, int diamonds, int tomes) {
    /** A ritual that costs nothing, and what a ritual has paid before its first checkpoint. */
    public static final RitualCost FREE = new RitualCost(0, 0, 0, 0, 0, 0);

    public RitualCost {
        if (essence < 0 || experience < 0 || lapis < 0 || amethyst < 0 || diamonds < 0 || tomes < 0) {
            throw new IllegalArgumentException("a ritual cannot cost a negative amount");
        }
    }

    /** Only the two currencies a purse holds. */
    public static RitualCost of(int essence, int experience) {
        return new RitualCost(essence, experience, 0, 0, 0, 0);
    }

    /**
     * How much of this price has to have been paid once {@code elapsed} of {@code duration} ticks are gone.
     *
     * <p><b>Rounded down</b>, so that nothing is owed before it has been earned: a single tome in a four-second
     * inscription is paid at the very end, not at the first checkpoint, and an interruption before then keeps it
     * on its pedestal. At or past the end the whole price is owed, so the rounding can never leave a remainder
     * unpaid at the result.
     *
     * <p>Long arithmetic, because a price times a tick count overflows an {@code int} well inside the range a
     * config might set.
     */
    public RitualCost owedBy(long elapsed, int duration) {
        if (duration <= 0) {
            throw new IllegalArgumentException("a ritual must take time");
        }
        if (elapsed >= duration) {
            return this;
        }
        long done = Math.max(0, elapsed);
        return new RitualCost(
            share(this.essence, done, duration), share(this.experience, done, duration),
            share(this.lapis, done, duration), share(this.amethyst, done, duration),
            share(this.diamonds, done, duration), share(this.tomes, done, duration));
    }

    /** This less what has already been paid. Throws rather than going negative, which would be a refund. */
    public RitualCost minus(RitualCost paid) {
        return new RitualCost(
            this.essence - paid.essence, this.experience - paid.experience,
            this.lapis - paid.lapis, this.amethyst - paid.amethyst,
            this.diamonds - paid.diamonds, this.tomes - paid.tomes);
    }

    public RitualCost plus(RitualCost more) {
        return new RitualCost(
            Math.addExact(this.essence, more.essence), Math.addExact(this.experience, more.experience),
            Math.addExact(this.lapis, more.lapis), Math.addExact(this.amethyst, more.amethyst),
            Math.addExact(this.diamonds, more.diamonds), Math.addExact(this.tomes, more.tomes));
    }

    public boolean isFree() {
        return this.equals(FREE);
    }

    private static int share(int total, long done, int duration) {
        return (int) (total * done / duration);
    }
}
