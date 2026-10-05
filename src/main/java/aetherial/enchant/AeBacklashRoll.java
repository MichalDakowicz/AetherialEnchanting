package aetherial.enchant;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import aetherial.AeConfig;
import aetherial.integrity.AeIntegrity;
import aetherial.integrity.AeIntegrityGrant;
import aetherial.rune.AeRunes;

/**
 * Rolls one use of one item against the backlash curve, and takes the integrity it costs.
 *
 * <p>Section 8 of the spec gives a backlash three consequences, and this class owns two and names the third: it
 * <b>spends integrity</b>, it reports what fired, and it says which enchantment fired so
 * the caller can apply <b>that enchantment's own flavoured consequence</b> from section 7's table. The
 * consequence itself is a thing done to a player in a world, and this class touches neither.
 *
 * <p><b>Rolled per enchantment, not per item.</b> That is forced by the third consequence rather than chosen: a
 * single combined roll would be the tidier probability and would have nothing to attribute the flavour to.
 * {@link BacklashChance#anyOf} exists for the surfaces that need to <i>state</i> one number for a whole item,
 * and it is a display of this, not a second implementation of it.
 *
 * <p><b>Grounding is read once and applied to every roll.</b> Section 9's stabiliser reduces the chance rather
 * than the cost — still-open 25 — so it belongs here, on the chance handed to {@link BacklashChance#chance},
 * and nowhere in what a firing then costs or does.
 *
 * <p><b>Scoped to the action.</b> An enchantment is rolled only when its backlash belongs to the use in hand —
 * see {@link BacklashAction}, which exists because Protection's consequence is about an incoming hit and a
 * chestplate is not swung. An enchantment whose action does not match is skipped rather than rolled and left
 * without a consequence, because a firing with no flavour still fizzles and still drains: the punishment
 * without the explanation.
 *
 * <p><b>Every roll is taken before any integrity is spent.</b> An item can carry several borrowed enchantments,
 * and charging each firing as it is found would make the result depend on the order the enchantment map
 * happened to iterate in once the pool ran low — the deepest enchantment paying full price on one swing and
 * nothing on the next, for no reason a player could ever see. Rolling first and spending once makes the order
 * irrelevant.
 *
 * <p><b>It grants the pool it is about to spend.</b> {@code AeIntegrityHandler}'s sweep normally gets there
 * first, but a sweep is a responsiveness mechanism and this is a correctness one: a use is the moment the
 * budget has to exist, whatever route put the enchantment on the item and however recently. {@link #chanceFor}
 * deliberately does <b>not</b> — it is the read a screen makes, on either side, and a display that wrote a
 * component would be a client deciding authoritative state.
 *
 * <p>Server side. The roll is authoritative state — it spends a component and fizzles an action — and a client
 * that rolled its own would disagree with the server on every swing.
 */
public final class AeBacklashRoll {
    private AeBacklashRoll() {}

    /**
     * One enchantment that backlashed on this use.
     *
     * @param enchantment  which one, so the caller can name it to the player.
     * @param level        the level it sits at on the item.
     * @param depthPastCap how far past its vanilla cap that is. Zero for a backlash-native enchantment, which
     *                     is dangerous at levels vanilla would grant — see {@link BacklashTiming#BASE}.
     * @param flavour      the consequence to apply, from section 7's table.
     */
    public record Firing(Holder<Enchantment> enchantment, int level, int depthPastCap, BacklashFlavour flavour) {}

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
         * Whether any firing occurred. Most handlers cancel the action; Aim Assist only loses its lock.
         *
         * <p>Once, however many enchantments fired. Handlers decide whether a firing cancels their action;
         * Aim Assist's arrow still flies even when its guidance fails.
         */
        public boolean fizzles() {
            return !this.firings.isEmpty();
        }

        /** Whether any firing carries this consequence, for a caller applying them one kind at a time. */
        public boolean has(BacklashFlavour flavour) {
            return this.firings.stream().anyMatch(firing -> firing.flavour() == flavour);
        }
    }

    /**
     * Rolls every enchantment on {@code stack} whose backlash belongs to {@code action}, and spends what fired.
     *
     * <p>Reads {@link DataComponents#ENCHANTMENTS} directly rather than going through
     * {@code EnchantmentHelper.getEnchantmentsForCrafting}, and the difference is not cosmetic: that helper
     * routes an enchanted book to {@code STORED_ENCHANTMENTS}, so using it would make a book in a player's hand
     * backlash for the enchantments it is carrying to the altar. A book is cargo, not a tool — nothing on it is
     * in use.
     *
     * @param rolls one number in {@code [0, 1)} per enchantment weighed. Passed in rather than taken from the
     *              level so that a gametest can make a backlash certain, or impossible, instead of swinging
     *              until one happens — see {@link AeBacklashDice}, which is where every caller in the mod gets
     *              it from and which records what an un-held roll cost the test suite.
     */
    public static Outcome roll(RegistryAccess access, ItemStack stack, BacklashAction action, DoubleSupplier rolls) {
        return roll(access, stack, action, rolls, enchantment -> true);
    }

    /** Selects effects relevant to this projectile, so a firework cannot lose an arrow-only lock. */
    public static Outcome roll(RegistryAccess access, ItemStack stack, BacklashAction action,
                               DoubleSupplier rolls, Predicate<Holder<Enchantment>> eligible) {
        if (AeRunes.isRune(stack)) {
            return Outcome.nothing();
        }
        List<Firing> firings = new ArrayList<>();

        // Before anything is read off the pool, make sure there is one. AeIntegrity.spend's own javadoc says
        // "a backlash fires only on an over-cap item, which always has one" -- and that was a description of an
        // intention rather than of the running game until something granted pools. Doing it here rather than
        // trusting AeIntegrityHandler's sweep to have run makes the sentence true by construction: whatever
        // route put the enchantment on this item, and however recently, the roll cannot find a dangerous stack
        // with no budget to spend. Idempotent, so the sweep and this cannot fight.
        AeIntegrityGrant.ensureFor(access, stack);

        boolean depleted = AeIntegrity.isDepleted(stack);
        int grounding = groundingLevel(stack);
        // Read once per use rather than once per enchantment, for the same reason the Grounding level is: the
        // config cannot change between two rolls of one swing, and reading it per enchantment would make an
        // item carrying three of them ask the same question three times in a hot path.
        boolean cancelEnabled = AeConfig.fullGroundingCancelsBacklash();

        forEachDangerous(access, stack, action, (enchantment, level, depth, flavour) -> {
            if (eligible.test(enchantment)
                    && BacklashChance.fires(chance(enchantment, depth, depleted, grounding, cancelEnabled),
                    rolls.getAsDouble())) {
                firings.add(new Firing(enchantment, level, depth, flavour));
            }
        });

        if (firings.isEmpty()) {
            return Outcome.nothing();
        }

        boolean doubled = firings.stream().anyMatch(firing -> firing.flavour() == BacklashFlavour.DOUBLE_DRAIN);
        int spent = AeIntegrity.spend(stack, BacklashChance.drain(firings.size(), doubled));
        return new Outcome(List.copyOf(firings), spent);
    }

    /**
     * The single figure a surface states for this item on this kind of use: the chance it backlashes at all.
     *
     * <p>For the altar's warning panel and the lookup screen of section 9. Takes no random source and changes
     * nothing, so it is safe on either logical side — the client has the enchantment component and the
     * integrity component, which is everything the answer needs.
     */
    public static double chanceFor(RegistryAccess access, ItemStack stack, BacklashAction action) {
        if (AeRunes.isRune(stack)) {
            return 0.0;
        }
        boolean depleted = AeIntegrity.isDepleted(stack);
        int grounding = groundingLevel(stack);
        boolean cancelEnabled = AeConfig.fullGroundingCancelsBacklash();
        List<Double> chances = new ArrayList<>();

        forEachDangerous(access, stack, action,
            (enchantment, level, depth, flavour) ->
                chances.add(chance(enchantment, depth, depleted, grounding, cancelEnabled)));

        double[] values = new double[chances.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = chances.get(i);
        }
        return BacklashChance.anyOf(values);
    }

    private static double chance(Holder<Enchantment> enchantment, int depth, boolean depleted,
            int grounding, boolean cancelEnabled) {
        double chance = BacklashChance.chance(depth, depleted, grounding, cancelEnabled);
        return enchantment.is(Enchantments.EFFICIENCY) ? chance * 0.25 : chance;
    }

    /**
     * How much Grounding this stack carries, or zero.
     *
     * <p>Read off {@link DataComponents#ENCHANTMENTS} for the same reason the roll is — an enchanted book
     * carrying Grounding to the altar is cargo, and would otherwise steady every other item in the hand that
     * held it. Looked up by iterating the component rather than through {@code EnchantmentHelper}, because the
     * helper needs a {@code Holder} and getting one means a registry lookup this method has no reason to do:
     * the component already holds the holders, and {@link Holder#is(net.minecraft.resources.ResourceKey)}
     * answers the question without resolving anything.
     *
     * <p><b>Read once per use, not once per enchantment.</b> Grounding protects the item, so an item carrying
     * three dangerous enchantments gets one level of protection applied to each of the three rolls rather than
     * a third of it each — which is what makes the stabiliser worth a slot on a heavily borrowed item at all.
     */
    private static int groundingLevel(ItemStack stack) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            if (enchantment.is(AeEnchantments.GROUNDING)) {
                return enchantments.getLevel(enchantment);
            }
        }
        return 0;
    }

    /** What {@link #forEachDangerous} hands back for each enchantment that could backlash on this use. */
    @FunctionalInterface
    private interface DangerousEnchantment {
        void accept(Holder<Enchantment> enchantment, int level, int depthPastCap, BacklashFlavour flavour);
    }

    /**
     * Walks the enchantments that could backlash on this use — the two gates, applied in one place.
     *
     * <p>Shared by the roll and the figure it displays <b>so that they cannot disagree</b>. A panel that
     * warned about an enchantment the roll then skipped, or stayed silent about one that fizzled the swing,
     * would be the kind of bug that is only ever found by a player who does not believe the tooltip.
     */
    private static void forEachDangerous(RegistryAccess access, ItemStack stack, BacklashAction action,
                                         DangerousEnchantment consumer) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (enchantments.isEmpty()) {
            return;
        }

        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            int level = enchantments.getLevel(enchantment);

            // The first gate, and it comes first for a reason: BacklashChance has a non-zero floor term for the
            // enchantments that are dangerous from level one, so anything reaching the curve without this check
            // would give an ordinary vanilla-legal Sharpness V a chance of fizzling.
            if (!AeBacklash.canBacklash(access, enchantment, level)) {
                continue;
            }

            // The second gate: this enchantment's consequence has to belong to the use in hand. An enchantment
            // with no row in section 7's table is refused here too, which is the safe direction -- an
            // enchantment the mod cannot explain to a player must not fizzle their swing.
            Optional<BacklashFlavour.Effect> effect = enchantment.unwrapKey()
                .flatMap(key -> BacklashFlavour.forEnchantment(key.identifier().toString()));
            if (effect.isEmpty() || !effect.get().appliesTo(action)) {
                continue;
            }

            int depth = OverCap.depthPastCap(level, enchantment.value().getMaxLevel());
            consumer.accept(enchantment, level, depth, effect.get().flavour());
        }
    }
}
