package aetherial.enchant;

import java.util.Optional;

/**
 * When an enchantment is capable of backlashing: from its first level, or only once pushed past its cap.
 *
 * <p>Section 9 of the spec makes this <b>a per-enchantment declaration rather than a global rule</b>. Some of
 * this mod's own enchantments are meant to be dangerous from level one — the backlash is what they <i>are</i>,
 * not a price for over-reaching — while everything the altar merely extends is safe at the levels vanilla
 * itself grants and dangerous only above them.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule. The codec that reads it from a
 * datapack lives in {@link EnchantmentBacklash} instead, which is why this enum resolves its own names through
 * {@link #byName} rather than implementing {@code StringRepresentable} — that interface would drag the game
 * into the one class the brazier rule, the tooltip and the backlash roll all have to agree with.
 *
 * <p>The spec's cost of this flexibility, stated so it is not rediscovered as a bug: <b>"backlash means
 * over-cap" stops being a rule that can be taught.</b> A player cannot tell a dangerous enchantment from a safe
 * one by looking at its level, which is exactly why section 9 makes the tooltip carry the answer.
 */
public enum BacklashTiming {
    /**
     * Dangerous from level one. Every level can backlash, including levels vanilla hands out freely.
     *
     * <p>This is what one of the mod's own backlash-native enchantments declares — Siphon, Echo, Arcing,
     * Stasis (section 9), where the backlash is the power inverted rather than a tax on it.
     *
     * <p>It also pulls a second rule in with it: section 14 requires that <b>anything able to backlash needs a
     * Brazier to create or apply</b>, so declaring this makes an enchantment mid-game rather than early. That
     * is not a side effect to be minimised — it is what keeps "anyone holding an item that drains integrity
     * owns a Brazier to refill it" true by construction, and therefore what makes gating refill behind the
     * Brazier safe at all.
     */
    BASE("base"),

    /**
     * Dangerous only above the enchantment's vanilla cap, which is the borrowed-power rule the mod is built on.
     *
     * <p><b>The default when no datapack says otherwise</b>, and deliberately the safe direction: a missing or
     * half-written entry can never make an enchantment newly dangerous, only leave it as vanilla has it. Every
     * enchantment the altar merely extends wants this and should not have to say so.
     */
    OVER_CAP("over_cap");

    /**
     * What an absent declaration means. Kept as a named constant rather than written at each call site, because
     * "no entry" is by far the common case and three consumers silently agreeing on a default is how they come
     * to disagree about it later.
     */
    public static final BacklashTiming DEFAULT = OVER_CAP;

    private final String serializedName;

    BacklashTiming(String serializedName) {
        this.serializedName = serializedName;
    }

    /** The name a datapack writes. Stable API: renaming one of these breaks every pack that used it. */
    public String serializedName() {
        return this.serializedName;
    }

    /** The timing a datapack named, or empty when it named something this version does not know. */
    public static Optional<BacklashTiming> byName(String name) {
        for (BacklashTiming timing : values()) {
            if (timing.serializedName.equals(name)) {
                return Optional.of(timing);
            }
        }
        return Optional.empty();
    }

    /**
     * Whether an enchantment with this timing, sitting at {@code level} on an item, is one that can backlash.
     *
     * <p>This is the single predicate the rest of the mod asks, and it is one method rather than two on
     * purpose. Three separate consumers need the same answer — the backlash roll itself, the tooltip line that
     * warns about it (section 9), and the Brazier requirement on creating or applying the enchantment (section
     * 14) — and a second method phrasing the same rule differently is how two of them end up disagreeing about
     * an edge.
     *
     * <p>Note that this answers <i>can</i>, not <i>does</i>. Whether a given use actually backlashes is a roll
     * against the chance curve, which is still-open question 21 and not arithmetic this class holds.
     */
    public boolean canBacklash(int level, int vanillaMaxLevel) {
        return switch (this) {
            // A level of zero or less is an enchantment that is not on the item. Answering "yes, dangerous"
            // there would make an absent enchantment demand a Brazier.
            case BASE -> level > 0;
            case OVER_CAP -> OverCap.isOverCap(level, vanillaMaxLevel);
        };
    }
}
