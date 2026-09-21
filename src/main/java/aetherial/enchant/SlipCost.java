package aetherial.enchant;

/**
 * What a mining slip takes out of the tool, as arithmetic.
 *
 * <p>Two lines of clamping, and they are here rather than inline in {@link BacklashEffects} for the reason the
 * workspace rule gives: this is the part that can be wrong, and putting it in a class with no
 * {@code net.minecraft} imports is what lets it be proved without a world. The rest of a slip — the hidden
 * fatigue, the cooldown sweep — is a thing done to a player and cannot be.
 *
 * <p><b>The rule is not a tuning number.</b> A slip never destroys the tool. Everything else in section 8 costs
 * a player time or a resource they can get back; a pickaxe carrying an over-cap enchantment and an integrity
 * pool is neither, and losing one to a coin flip would be the single worst outcome the mod can produce. It is
 * the same sentence behind Soulbound's backlash and behind section 14's loot teaser: <b>the mod destroys
 * nothing.</b>
 */
public final class SlipCost {
    private SlipCost() {}

    /**
     * The damage value a chipped tool should end up at.
     *
     * <p>Clamped to one short of the maximum, so the tool always survives however unlucky or however worn it
     * already was. Never moves backwards either: a tool at the clamp stays exactly where it is rather than
     * being quietly repaired by a punishment.
     *
     * @param currentDamage what the tool has taken so far.
     * @param maxDamage     its total durability. Zero or less means it has no bar, and nothing happens.
     * @param chip          how much a slip would like to take.
     * @return the new damage value, which is never less than {@code currentDamage} and never reaches
     *         {@code maxDamage}.
     */
    public static int chippedDamage(int currentDamage, int maxDamage, int chip) {
        if (maxDamage <= 0 || chip <= 0) {
            return currentDamage;
        }
        return Math.max(currentDamage, Math.min(currentDamage + chip, maxDamage - 1));
    }
}
