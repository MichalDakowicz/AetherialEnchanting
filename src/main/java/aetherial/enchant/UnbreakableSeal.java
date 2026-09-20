package aetherial.enchant;

/**
 * The arithmetic of making Unbreaking X mean what it says, and of undoing it.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule. {@code AeUnbreakable} is the
 * half that touches components; everything decidable from three integers is decided here so it can be tested
 * without a game.
 *
 * <p><b>Why any of this exists.</b> Vanilla's Unbreaking is a {@code fraction} of two linears that approaches a
 * ceiling without reaching it: at level X a tool sits at 10/11 ≈ 91% and a piece of armour at 20/55 ≈ 36% (§37
 * of the workspace API notes). The armour figure is barely above vanilla III's 30%. So the name had to be made
 * true rather than approached, and the way it is made true is vanilla's own {@code unbreakable} component —
 * chosen over a mod-side 100%-skip so the item reads as unbreakable to every other mod and to the tooltip
 * without being taught to (still-open 26).
 *
 * <p><b>Two decisions the user settled, and they are a pair.</b> Reaching X <em>repairs the item to full</em>,
 * so unbreakable and pristine arrive together rather than freezing a half-worn bar that can never move again.
 * Extraction <em>gives the damage back</em> — the item returns as worn as it was when it was sealed. Taken
 * together they make the seal a loan rather than a gift: the wear is held, not forgiven, and the only way to
 * keep the repair is to keep the level.
 */
public final class UnbreakableSeal {
    private UnbreakableSeal() {}

    /**
     * Whether reaching this level is what seals an item — the top of the declared ladder and nothing below it.
     *
     * <p>Keyed on the declared ceiling rather than on the literal number ten, because the ceiling is a datapack
     * value and a pack that declares Unbreaking VIII means VIII to be the level that delivers on the name. The
     * spec's number is a default, not a constant, and hardcoding it here would make the datapack a lie.
     */
    public static boolean sealsAt(int level, int vanillaMaxLevel, int declaredCeiling) {
        int ceiling = OverCap.clampCeiling(declaredCeiling, vanillaMaxLevel);
        // A ceiling that was never raised is an enchantment this mod does not extend, and sealing on a level
        // vanilla hands out itself would make an ordinary enchanting table produce unbreakable gear.
        return ceiling > vanillaMaxLevel && level >= ceiling;
    }

    /**
     * The damage an item should carry after the seal is lifted, given what was stored and the item's own limit.
     *
     * <p>Clamped below {@code maxDamage} rather than to it, and the difference is the whole reason this is a
     * function rather than a field read. An item whose damage equals its maximum is an item that breaks on the
     * next tick that looks at it, so handing that back would mean a player pays for an extraction ritual and
     * watches the tool shatter in the altar. The stored value cannot legitimately reach the maximum — an item
     * that damaged would already have broken before it was ever sealed — so this only fires on a stack somebody
     * edited, and the friendly reading is the right one for a case nobody can reach by playing.
     */
    public static int restoredDamage(int sealedDamage, int maxDamage) {
        if (maxDamage <= 0) {
            // Not a damageable item any more. Whatever it became, it has no damage to restore.
            return 0;
        }
        return Math.clamp(sealedDamage, 0, maxDamage - 1);
    }
}
