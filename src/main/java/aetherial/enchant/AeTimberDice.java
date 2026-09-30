package aetherial.enchant;

import java.util.function.DoubleSupplier;

import net.minecraft.server.level.ServerLevel;

/**
 * The roll that decides whether a log fells its tree, and the one place a test can hold it still.
 *
 * <p>Timber is chance-gated at every base level, so a gametest that wants to know what a fell <i>does</i> would
 * otherwise swing until the coin landed, and one that wants to know a miss leaves the tree alone would pass on
 * a lucky streak of misses. Same seam and same shape as {@link AeBacklashDice}, and deliberately <b>not shared
 * with it</b>: the gametest server holds the backlash dice at {@code NEVER} for every case, and the two are
 * wanted at opposite settings by the cases that use them.
 *
 * <p>Unlike the backlash dice, <b>nothing holds this one by default</b>. Only a case with a Timber axe rolls it,
 * so there is no bystander to protect, and a default hold would have hidden a case that forgot to set it.
 * A case that sets it restores what was there before, in a {@code finally}.
 */
public final class AeTimberDice {
    /** Rolls so high that nothing ever fells: {@link TimberChance#fells} is strictly less-than. */
    public static final DoubleSupplier NEVER = () -> 1.0;

    /** Rolls so low that every level with any chance fells. */
    public static final DoubleSupplier ALWAYS = () -> 0.0;

    /** Null in production and in a dev client. Written by tests, read from the server thread. */
    private static volatile DoubleSupplier held;

    private AeTimberDice() {}

    /** The rolls this level's fells are decided by: its own random, unless something is holding them. */
    public static DoubleSupplier of(ServerLevel level) {
        DoubleSupplier fixed = held;
        return fixed != null ? fixed : level.getRandom()::nextDouble;
    }

    /** Holds every fell roll to one value, or releases them with null. <b>Gametests only.</b> */
    public static void hold(DoubleSupplier rolls) {
        held = rolls;
    }

    /** What is being held, or null if the rolls are the level's own. For a test restoring what it replaced. */
    public static DoubleSupplier heldRolls() {
        return held;
    }
}
