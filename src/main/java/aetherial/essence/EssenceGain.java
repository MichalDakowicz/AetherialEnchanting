package aetherial.essence;

/**
 * How much essence a thing a player did is worth. <b>The one home for essence's earning rates.</b>
 *
 * <p>Section 10 names essence renewable upkeep that must never dead-end, and gives no numbers at all. Every
 * number here is therefore provisional and lives only here — no call site carries one, so retuning the economy
 * is an edit to this file and nothing else. Still-open 5.
 *
 * <p>Game-free, per the workspace rule, which is also why the randomness is a supplied {@code roll} rather than
 * a {@code RandomSource}: the same split {@code BacklashChance.fires} already uses, and what lets the awkward
 * case — a kill worth less than one whole point of essence — be asserted rather than hoped for.
 */
public final class EssenceGain {
    /**
     * Essence banked per point of experience a kill was worth.
     *
     * <p><b>Derived from vanilla's own number rather than from a table of our own</b>, and that is the decision
     * rather than the rate. Experience is already the game's opinion of how significant a kill was — a chicken
     * and a wither differ by three orders of magnitude — so riding it means a zombie is worth little and a boss
     * is worth a lot with no per-mob list for this mod to own, get wrong, or fail to extend to modded mobs.
     *
     * <p>It also settles "renewable, never dead-ends" by construction: experience is infinitely renewable, so
     * essence is too, whatever else is added later.
     */
    public static final double PER_EXPERIENCE = 0.25;

    private EssenceGain() {}

    /**
     * What a kill worth {@code experience} points banks.
     *
     * <p><b>Floor plus a fractional chance</b>, which is vanilla's own idiom for the same problem and is already
     * used in this mod for auto-smelt's experience. It matters here more than it looks: at a quarter-point per
     * experience, a chicken worth one or two experience is worth <i>less than one whole point of essence</i>, and
     * plain integer arithmetic would floor that to nothing forever. A player who killed nothing but chickens
     * would bank nothing at all and have no way to discover why. Paying the fraction as a chance makes every
     * kill worth its expected value however small, which is the only version of this that cannot dead-end.
     *
     * @param experience what the kill dropped, from {@code LivingExperienceDropEvent}. Zero or less banks
     *                   nothing — a mob killed in a way that drops no experience is not a source.
     * @param roll       a value in {@code [0, 1)}. Supplied so this stays game-free and testable; a caller
     *                   passes {@code random.nextDouble()}.
     */
    public static int forExperience(int experience, double roll) {
        if (experience <= 0) {
            return 0;
        }
        double exact = experience * PER_EXPERIENCE;
        int whole = (int) exact;
        double fraction = exact - whole;
        return roll < fraction ? whole + 1 : whole;
    }
}
