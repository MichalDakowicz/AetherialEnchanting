package aetherial.enchant;

/**
 * Renewal's arithmetic: how much integrity a repair tick restores, and what it costs in essence.
 * <b>The one home for its numbers.</b>
 *
 * <p>Section 9 names the enchantment and gives it one sentence — <i>slowly restores integrity from the
 * player's stored essence, without a visit to the altar</i> — and no figures at all. So every constant here is
 * provisional and lives only here; no call site carries one, and retuning Renewal is an edit to this file and
 * nothing else. The rate belongs with still-open 16, and {@link #ESSENCE_PER_POINT} belongs with still-open 22,
 * which asks what a point of integrity costs at the altar. <b>Those two numbers should be the same number</b>
 * when the altar's refill is built, and this is deliberately the file it will be taken from rather than a
 * second opinion about it.
 *
 * <p>Game-free, per the workspace rule, and that is what makes the rule below assertable rather than hoped
 * for.
 *
 * <p><b>The rule that matters here is the one about not being able to pay.</b> A player whose essence will not
 * cover a whole point of integrity restores <i>nothing</i> — not a free point, and not a fraction of one
 * charged as a whole. Renewal is Mending's analogue and Mending is free, so the temptation to let it tick over
 * on an empty bank is real; giving in to it would make the essence pool's second job (section 9's stated
 * reason for this enchantment existing) decorative, and integrity would repair itself for nothing as long as
 * the player waited. The cost is the feature.
 */
public final class RenewalRepair {
    /**
     * How often a repair happens, in ticks. Five seconds.
     *
     * <p>"Slowly" is the spec's word and this is the whole of what enforces it. Deliberately coarse rather
     * than one point a tick at a fraction of an essence each: integer arithmetic on a per-tick rate cannot
     * express "less than one point per tick" without either rounding up to a torrent or down to nothing, and
     * the fractional-chance idiom {@code EssenceGain} uses to dodge that would make a repair tick a coin flip
     * a player cannot see. A slower clock with whole numbers on it is legible — a player can watch the bar
     * move and count.
     */
    public static final int INTERVAL_TICKS = 100;

    /**
     * Integrity points restored per repair tick, per level of Renewal.
     *
     * <p>Linear in level because the level is the only axis Renewal has. It does not scale with depth past the
     * cap the way section 7's costs do: what a backlash took out of the pool is the same size whatever put the
     * item over the cap, so what puts it back should be too.
     */
    public static final int POINTS_PER_LEVEL = 1;

    /**
     * Essence spent per point of integrity restored.
     *
     * <p>One for one, which is a placeholder and not a claim. The real number is still-open 22's third part —
     * <i>essence cost per point refilled</i> — and it is the altar's question as much as Renewal's. Put here
     * rather than left as a bare {@code 1} at the call site so that answering it once answers it everywhere.
     */
    public static final int ESSENCE_PER_POINT = 1;

    private RenewalRepair() {}

    /**
     * Whether this is a tick on which Renewal does anything at all.
     *
     * <p>Keyed to the level's own game time rather than to a counter per player or per item, so that every
     * Renewal item in the world repairs on the same tick. A per-item counter would be the more obvious build
     * and is the wrong one twice over: it would have to be stored somewhere (a fourth thing on the stack, for
     * a clock), and it would stagger the repairs so that two identical items visibly disagreed about when
     * their bars moved.
     *
     * <p>{@code floorMod} rather than {@code %} because a level's game time is only non-negative by
     * convention — commands can set it, and a negative remainder would silently never equal zero, turning
     * Renewal off with no error anywhere.
     */
    public static boolean isRepairTick(long gameTime) {
        return Math.floorMod(gameTime, INTERVAL_TICKS) == 0;
    }

    /**
     * How many points of integrity this item actually gets back on a repair tick.
     *
     * <p>The smallest of three limits, and each one is a different kind of "no": what the enchantment is
     * allowed to do, what the item has room for, and what the player can pay for. Returning the minimum rather
     * than checking them in some order means the caller never has to know which one bound — it charges for
     * what came back and the three stay independent.
     *
     * @param enchantmentLevel Renewal's level on the item. Zero or less restores nothing, which is how a
     *                         caller may ask about an item that does not carry it at all.
     * @param missing          {@code Integrity.missing()} — points below full. A full pool restores nothing
     *                         and, more to the point, <b>costs nothing</b>: Renewal must not quietly drain a
     *                         player's essence into an item that is already whole.
     * @param essenceBalance   what the player has banked. Whole points only — see the class javadoc.
     */
    public static int pointsFor(int enchantmentLevel, int missing, int essenceBalance) {
        if (enchantmentLevel <= 0 || missing <= 0 || essenceBalance <= 0) {
            return 0;
        }

        int allowance = enchantmentLevel * POINTS_PER_LEVEL;
        int affordable = essenceBalance / ESSENCE_PER_POINT;
        return Math.min(Math.min(allowance, missing), affordable);
    }

    /** What {@code points} of repair costs. The caller charges this and no other figure. */
    public static int essenceFor(int points) {
        return Math.max(0, points) * ESSENCE_PER_POINT;
    }
}
