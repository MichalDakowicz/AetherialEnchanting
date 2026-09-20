package aetherial.enchant;

/**
 * The arithmetic of a level sitting past its enchantment's vanilla cap.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule. Every balance complaint this
 * mod ever receives will be about these numbers, so they have to be answerable without starting a game.
 *
 * <p><b>Two different ceilings are in play, and conflating them is the mistake this class exists to prevent:</b>
 * <ul>
 *   <li>the enchantment's <em>vanilla</em> {@code max_level}, which is what "past the cap" is measured from,
 *       and which stays whatever vanilla says it is because this mod overrides no vanilla file;
 *   <li>the mod's own <em>declared ceiling</em> for that enchantment, which is how far past the cap it may be
 *       pushed. Each enchantment declares its own; there is deliberately no global "+N" rule, because an extra
 *       Fortune level is worth far more than an extra Sharpness level.
 * </ul>
 *
 * <p>Neither is a constant. {@link #ABSOLUTE_MAX} is, and it is a storage limit rather than a design choice.
 */
public final class OverCap {
    /**
     * The hard limit the storage layer imposes, straight from {@code ItemEnchantments.Mutable}:
     *
     * <pre>{@code this.enchantments.put(enchantment, Math.min(level, 255)); }</pre>
     *
     * <p>Nothing above this can be stored at all, so a declared ceiling above it would be a number that
     * silently does not mean what it says — the datapack would read XX and the item would hold 255. Clamping
     * here rather than validating at load time is deliberate: a datapack that asks for too much should get the
     * most the game can give it, not fail to load. See section 36 of the workspace API notes.
     */
    public static final int ABSOLUTE_MAX = 255;

    private OverCap() {}

    /**
     * Brings a declared ceiling into the range that can actually mean something for this enchantment.
     *
     * <p>A ceiling below the enchantment's vanilla maximum is clamped <em>up</em> to it rather than rejected.
     * Such a value is not an error worth refusing a datapack over — vanilla already grants those levels through
     * the enchanting table, and this mod overrides nothing, so a lower number could not take them away even if
     * it wanted to. Treating it as "no extension" is the only reading that is true of the running game.
     */
    public static int clampCeiling(int declaredCeiling, int vanillaMaxLevel) {
        return Math.min(ABSOLUTE_MAX, Math.max(declaredCeiling, vanillaMaxLevel));
    }

    /**
     * Whether this level is one vanilla would never grant.
     *
     * <p>This used to say "and therefore one that can backlash", which section 9 has since made untrue in one
     * direction: an enchantment may declare itself dangerous from level one, so over-cap is sufficient for
     * backlash but not necessary. {@link BacklashTiming#canBacklash} is the predicate that knows both cases and
     * the one every consumer should ask; this stays the plain arithmetic question it always was.
     */
    public static boolean isOverCap(int level, int vanillaMaxLevel) {
        return level > vanillaMaxLevel;
    }

    /**
     * How far past the cap this level sits: 0 at or below the cap, 1 for the first borrowed level, and so on.
     *
     * <p>This is the number the rest of the mod scales against — backlash chance grows with it, and the tooltip
     * numeral deepens in colour with it — so it is defined once, here, rather than recomputed per consumer.
     */
    public static int depthPastCap(int level, int vanillaMaxLevel) {
        return Math.max(0, level - vanillaMaxLevel);
    }

    /** Whether there is any room left below the declared ceiling. Says nothing about who may use that room. */
    public static boolean isBelowCeiling(int level, int vanillaMaxLevel, int declaredCeiling) {
        return level < clampCeiling(declaredCeiling, vanillaMaxLevel);
    }

    /**
     * Whether the altar will raise this enchantment: it must be at or past its vanilla cap already, and there
     * must be room below the declared ceiling.
     *
     * <p>The "already at cap" half is a design rule, not an arithmetic one — the altar is not a substitute for
     * the enchanting table and the anvil, and letting it grind Sharpness I to V would make both irrelevant. It
     * lives here rather than in the altar's own code so the GUI, the tooltip and the altar cannot disagree
     * about what is offerable.
     */
    public static boolean isAltarEligible(int level, int vanillaMaxLevel, int declaredCeiling) {
        return level >= vanillaMaxLevel && isBelowCeiling(level, vanillaMaxLevel, declaredCeiling);
    }
}
