package aetherial.enchant;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import aetherial.integrity.AeIntegrity;

/**
 * Rolls one use of one item against the backlash curve, and takes the integrity it costs.
 *
 * <p>Section 8 of the spec gives a backlash three consequences, and this class owns exactly one and a half of
 * them: it <b>spends integrity</b>, and it reports whether the action <b>fizzles</b>. The third — that
 * enchantment's own flavoured consequence, from the table in section 7 — is named in the outcome and applied by
 * the caller, because a flavour hit is a thing done to a player in a world and this class touches neither.
 *
 * <p><b>Rolled per enchantment, not per item.</b> That is forced by the third consequence rather than chosen:
 * a single combined roll would be the tidier probability and would have nothing to attribute the flavour to.
 * {@link BacklashChance#anyOf} exists for the surfaces that need to <i>state</i> one number for a whole item,
 * and it is a display of this, not a second implementation of it.
 *
 * <p><b>Every roll is taken before any integrity is spent.</b> An item can carry several borrowed enchantments,
 * and charging each firing as it is found would make the result depend on the order the enchantment map
 * happened to iterate in once the pool ran low — the deepest enchantment paying full price on one swing and
 * nothing on the next, for no reason a player could ever see. Rolling first and spending once makes the order
 * irrelevant.
 *
 * <p>Server side. The roll is authoritative state — it spends a component and fizzles an action — and a client
 * that rolled its own would disagree with the server on every swing.
 */
public final class AeBacklashRoll {
    private AeBacklashRoll() {}

    /**
     * One enchantment that backlashed on this use.
     *
     * @param enchantment  which one, so the caller can apply its flavoured consequence and name it to the
     *                     player.
     * @param level        the level it sits at on the item.
     * @param depthPastCap how far past its vanilla cap that is. Zero for a backlash-native enchantment, which
     *                     is dangerous at levels vanilla would grant — see {@link BacklashTiming#BASE}.
     */
    public record Firing(Holder<Enchantment> enchantment, int level, int depthPastCap) {}

    /**
     * What one use came to.
     *
     * @param firings        every enchantment that backlashed, possibly none. Never null.
     * @param integritySpent what was actually taken off the pool, which is less than the firings asked for when
     *                       the pool ran out and zero when the stack has no pool at all.
     */
    public record Outcome(List<Firing> firings, int integritySpent) {
        private static final Outcome NOTHING = new Outcome(List.of(), 0);

        /** The common case by a wide margin: the use went through untouched. */
        public static Outcome nothing() {
            return NOTHING;
        }

        /**
         * Whether the action is cancelled — the swing deals no damage, the block does not break.
         *
         * <p>Once, however many enchantments fired. Section 8 makes tempo the currency because it reads
         * clearest in the moment, and an action cannot be cancelled twice.
         */
        public boolean fizzles() {
            return !this.firings.isEmpty();
        }
    }

    /**
     * Rolls every enchantment on {@code stack} that is capable of backlashing, and spends what fired.
     *
     * <p>Reads {@link DataComponents#ENCHANTMENTS} directly rather than going through
     * {@code EnchantmentHelper.getEnchantmentsForCrafting}, and the difference is not cosmetic: that helper
     * routes an enchanted book to {@code STORED_ENCHANTMENTS}, so using it would make a book in a player's hand
     * backlash for the enchantments it is carrying to the altar. A book is cargo, not a tool — nothing on it is
     * in use.
     *
     * @param random the source to roll against. Passed in rather than taken from the level, so a gametest can
     *               make a backlash certain instead of swinging until one happens.
     */
    public static Outcome roll(RegistryAccess access, ItemStack stack, RandomSource random) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (enchantments.isEmpty()) {
            return Outcome.nothing();
        }

        // An item with no pool at all still rolls. It is reachable today only through a command -- the altar
        // grants a pool with the level -- and the alternative reading, that a missing pool means immunity,
        // would make "over-cap is dangerous" false for exactly the items a player built by hand to test it.
        // The spend below reports zero and nothing pretends otherwise.
        boolean depleted = AeIntegrity.isDepleted(stack);

        List<Firing> firings = new ArrayList<>();
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            int level = enchantments.getLevel(enchantment);

            // The gate, and it comes first for a reason: BacklashChance has a non-zero floor term for the
            // enchantments that are dangerous from level one, so anything reaching the curve without this
            // check would give an ordinary vanilla-legal Sharpness V a chance of fizzling.
            if (!AeBacklash.canBacklash(access, enchantment, level)) {
                continue;
            }

            int depth = OverCap.depthPastCap(level, enchantment.value().getMaxLevel());
            if (BacklashChance.fires(BacklashChance.chance(depth, depleted), random.nextDouble())) {
                firings.add(new Firing(enchantment, level, depth));
            }
        }

        if (firings.isEmpty()) {
            return Outcome.nothing();
        }

        int spent = AeIntegrity.spend(stack, firings.size() * BacklashChance.DRAIN_PER_BACKLASH);
        return new Outcome(List.copyOf(firings), spent);
    }

    /**
     * The single figure a surface states for this item: the chance that this use backlashes at all.
     *
     * <p>For the altar's warning panel and the lookup screen of section 9. Takes no random source and changes
     * nothing, so it is safe on either logical side — the client has the enchantment component and the
     * integrity component, which is everything the answer needs.
     */
    public static double chanceFor(RegistryAccess access, ItemStack stack) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (enchantments.isEmpty()) {
            return 0.0;
        }

        boolean depleted = AeIntegrity.isDepleted(stack);
        List<Double> chances = new ArrayList<>();
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            int level = enchantments.getLevel(enchantment);
            if (!AeBacklash.canBacklash(access, enchantment, level)) {
                continue;
            }
            int depth = OverCap.depthPastCap(level, enchantment.value().getMaxLevel());
            chances.add(BacklashChance.chance(depth, depleted));
        }

        double[] values = new double[chances.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = chances.get(i);
        }
        return BacklashChance.anyOf(values);
    }
}
