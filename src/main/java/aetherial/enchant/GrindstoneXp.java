package aetherial.enchant;

/**
 * How much more experience a grindstone pays for stripping an enchantment. <b>The one home for those numbers.</b>
 *
 * <p>Vanilla pays for a strip in proportion to what the enchantment would have cost to roll: the sum of
 * {@code getMinCost(level)} over every non-curse enchantment on both inputs, halved and rounded up, plus a random
 * roll of up to that half again. That is a fine shape and a poor rate — grinding a well-enchanted piece returns
 * a fraction of what it took to make, so the grindstone is a way to clear a slot rather than a source of
 * anything. This class does not change the shape; it raises the rate, and raises it further for the two kinds
 * of enchantment this mod is about.
 *
 * <p>Game-free, per the workspace rule: the handler reads the enchantments off the stacks and hands this class
 * plain integers, so the multipliers and the rounding are answerable without a game.
 *
 * <p><b>Both multipliers are provisional</b> and live only here, so retuning is an edit to this file and to
 * nothing else. {@link #BASE_MULTIPLIER} was given by the user (2.5); {@link #AETHERIAL_MULTIPLIER} was asked
 * for as "even more" with no figure, and 4.0 is a placeholder for that.
 */
public final class GrindstoneXp {
    /**
     * Applied to every ordinary enchantment: vanilla levels of vanilla enchantments, up to the vanilla cap.
     *
     * <p>Not applied to curses. Vanilla's grindstone leaves curses on the item and pays nothing for them, and
     * this mod keeps that: a curse is removed at the altar (section 6), and paying more to <i>skip</i> a curse
     * would make the grindstone a second, cheaper door into a job that already has an owner.
     */
    public static final double BASE_MULTIPLIER = 2.5;

    /**
     * Applied to what this mod is about: every level past an enchantment's vanilla cap, and the whole of an
     * enchantment this mod added.
     *
     * <p><b>One multiplier for both rather than one each.</b> The request grouped them, and the codebase
     * already treats them as one tier — {@code AeExtraction.Candidate.aetherialTier} keeps the XP stake for
     * "borrowed levels and this mod's own enchantments" on the same footing. Two constants would be two
     * numbers to keep apart without a design reason to.
     */
    public static final double AETHERIAL_MULTIPLIER = 4.0;

    private GrindstoneXp() {}

    /**
     * What one enchantment at one level contributes, after weighting.
     *
     * <p><b>Weighted by piece, not by the level as a whole,</b> and that is the point of taking two costs. A
     * Sharpness VII is Sharpness V's cost at the ordinary rate plus the two borrowed levels' cost at the higher
     * one, so the grindstone never pays a cliff at the cap: the sixth level is worth what it adds, not what the
     * whole enchantment would be worth if it were treated as aetherial from that level. The alternative — one
     * multiplier chosen by whether the level is over cap — was rejected for exactly that cliff; it makes VI
     * pay several times what V does.
     *
     * @param cost             {@code getMinCost(level)} for the level actually on the item.
     * @param costAtVanillaMax {@code getMinCost(min(level, vanilla max))}. Equal to {@code cost} for any level
     *                         at or below the cap, which is what makes the past-cap share zero there.
     * @param own              whether the enchantment is one this mod added. Its whole cost is aetherial, cap
     *                         or no cap: there is no ordinary rate to charge it at.
     */
    public static double weightedCost(int cost, int costAtVanillaMax, boolean own) {
        if (own) {
            return cost * AETHERIAL_MULTIPLIER;
        }
        // A datapack can declare a per-level cost that shrinks. Cost below the cap's cost is then "no share
        // past the cap", not a negative one that quietly subtracts from what the rest of the item earned.
        int ordinary = Math.min(cost, costAtVanillaMax);
        int pastCap = Math.max(0, cost - costAtVanillaMax);
        return ordinary * BASE_MULTIPLIER + pastCap * AETHERIAL_MULTIPLIER;
    }

    /**
     * Rescales vanilla's rolled payout by how much more the inputs are worth than vanilla counted them.
     *
     * <p><b>Scaling the roll rather than recomputing it.</b> Vanilla's payout is half the total cost plus a
     * random amount up to that half again. Rebuilding that here would duplicate a formula that lives in
     * {@code GrindstoneMenu} and would drift the day it changes; multiplying the roll it already made by
     * {@code weighted / vanilla} keeps its whole distribution — same floor, same ceiling, same spread — and
     * only stretches it. Every input weighted at the same rate is then exactly that rate times vanilla's number,
     * and a mix lands between the rates in proportion to where the cost sits.
     *
     * @param rolledXp    what vanilla was about to award.
     * @param vanillaCost the unweighted total, {@code getMinCost} summed over the non-curse enchantments.
     * @param weightedCost the same sum through {@link #weightedCost}.
     * @return the scaled payout. Unchanged when there is nothing to scale by: no experience was coming, or the
     *         inputs held nothing that costs anything (curses only, or a plain item being repaired), where a
     *         ratio would be zero over zero.
     */
    public static int scale(int rolledXp, long vanillaCost, double weightedCost) {
        if (rolledXp <= 0 || vanillaCost <= 0) {
            return rolledXp;
        }
        double scaled = rolledXp * (weightedCost / vanillaCost);
        // Enchantments up to level 255 exist, so the product can leave int range; an orb cannot carry that.
        return (int) Math.min(Integer.MAX_VALUE, Math.round(scaled));
    }
}
