package aetherial.extract;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import aetherial.AetherialEnchanting;
import aetherial.block.AltarBlockEntity;
import aetherial.enchant.AeItemEnchantments;
import aetherial.enchant.AeRemovalCleanup;
import aetherial.enchant.OverCap;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * Section 5's extraction, as it happens in a world: enchantments come off an item onto physical enchanted
 * books, and the player pays in essence; aetherial-tier enchantments also cost experience.
 *
 * <p><b>Lossless, and that is the whole of section 5's first decision.</b> What comes off is exactly what was
 * on — same enchantment, same level — because lossy extraction reads as punitive and players respond by never
 * extracting anything, which kills the feature and the library with it. Nothing here degrades, rounds down or
 * takes a cut.
 *
 * <p><b>It decides, it charges and it writes — and it does those in that order, once.</b> {@link #verdict} is
 * the question a GUI asks on every click and is free of consequences; {@link #perform} asks it again before
 * touching anything. That second ask is not redundant: the first ran on a client's copy of the world several
 * ticks and one network round trip earlier, and a write path that trusts a check made over there is the shape
 * of every duplication exploit ever shipped. It is the same split {@code AltarUpgrade} and {@code OverCapWriter}
 * already use.
 *
 * <p><b>The price is taken before anything is removed, and the whole ritual is refused if it cannot
 * be.</b> The alternative — strip first, charge after — leaves a player who ran out of essence between the two
 * with an item that lost its enchantments for free. The order here makes that state unreachable rather than
 * unlikely.
 *
 * <p><b>The room decides how many come off at once.</b> Section 14 gives the Unbinding Stone extraction, and
 * its count — not its presence — is what sets the batch: {@code steps(UNBINDING_STONE)}, the same whole-steps
 * curve Braziers use for over-cap depth. One clear stone is one enchantment per ritual, so the role means
 * something from the first block placed and keeps meaning something after the fourth.
 *
 * <p><b>The pockets arrive as a {@link Purse} rather than as a player</b>, and that is not tidiness. Reading
 * essence off a mock server player throws at 26.2 — the synced-attachment trap in the API notes — so an
 * operation typed on {@code ServerPlayer} would be one no gametest could ever reach, and the property most
 * worth testing here is that a refusal costs nothing. The seam is the same one {@code AeBacklashDice} makes
 * for the backlash coin.
 *
 * <p>Server side throughout. It spends a player's banked essence, sometimes their experience, and rewrites an
 * item's components, none of which a client may decide.
 */
public final class AeExtraction {
    private AeExtraction() {}

    /**
     * One enchantment an item is carrying, as the altar's screen needs to show it.
     *
     * @param enchantment the holder, so the caller can name it and so {@link #perform} can remove exactly it.
     * @param level       the level on the item, which is what the library will store and what the price reads.
     * @param curse       whether it is in {@code #minecraft:curse}. Section 6's operation, not this one.
     * @param depth       how far past its own vanilla maximum it sits; zero for an ordinary level. <b>Carried
     *                    as a number rather than as the boolean it used to be</b>, because section 5's ritual
     *                    prices and risks itself by depth, and a caller that had to recompute it from the
     *                    holder would be a second reading of the same fact — the shape of every disagreement
     *                    between what a screen charges and what a server takes.
     */
    public record Candidate(Holder<Enchantment> enchantment, int level, boolean curse, int depth) {
        /** Borrowed levels and this mod's own enchantments keep the XP stake when pulled. */
        public boolean aetherialTier() {
            return this.overCap() || aetherial.enchant.AeEnchantmentProfile.isAetherial(this.enchantment);
        }

        /** Whether it sits past its vanilla cap at all. Section 5's ritual, not ordinary extraction. */
        public boolean overCap() {
            return this.depth > 0;
        }

        /** Whether ordinary extraction can take this one at all, whatever the room and the pockets say. */
        public boolean takeable() {
            return !this.curse && !this.overCap();
        }

        /**
         * Whether section 5's over-cap ritual can take it.
         *
         * <p>The complement of {@link #takeable} over everything that is not a curse. A cursed over-cap level
         * belongs to neither door — section 6 owns curses whatever level they sit at — so the two predicates
         * do not partition the item between them, and that gap is the third operation rather than an oversight.
         */
        public boolean ritualable() {
            return !this.curse && this.overCap();
        }
    }

    /**
     * Everything on the stack, in a fixed order.
     *
     * <p><b>Ordered, because the selection travels as indices.</b> The screen ticks rows and the menu sends
     * numbers, and {@code ItemEnchantments} iterates a hash map — so an unordered list would mean the row a
     * player clicked and the enchantment the server pulled were the same thing only by luck. Sorted by id, for
     * the same reason {@code LibraryEntry} sorts by id: it is the one key both sides can compute without
     * agreeing on anything first.
     *
     * <p>Curses and over-cap levels are <b>listed rather than hidden</b>. A player who cannot see the curse on
     * their found sword cannot understand why the altar will not touch it, and section 6 wants them to go
     * looking for the operation that will.
     */
    public static List<Candidate> candidates(ItemStack stack) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        List<Candidate> found = new ArrayList<>(enchantments.size());

        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            int level = enchantments.getLevel(enchantment);
            found.add(new Candidate(
                enchantment,
                level,
                enchantment.is(EnchantmentTags.CURSE),
                OverCap.depthPastCap(level, enchantment.value().getMaxLevel())));
        }

        found.sort(Comparator.comparing(candidate -> candidate.enchantment()
            .unwrapKey().map(key -> key.identifier().toString()).orElse("")));
        return List.copyOf(found);
    }

    /** How many enchantments this room can pull in one ritual. Zero when it has no Unbinding Stone. */
    public static int allowance(RoomSurvey room) {
        return room.steps(ComponentRole.UNBINDING_STONE);
    }

    /**
     * Whether the altar will do it, and why not.
     *
     * <p>Takes the chosen candidates rather than indices, so that the answer cannot depend on a list the caller
     * built differently from the one {@link #perform} will build. Both go through {@link #candidates}.
     */
    public static ExtractionVerdict verdict(ServerLevel level, AltarBlockEntity altar, Purse purse,
                                            ItemStack stack, List<Candidate> chosen) {
        return ExtractionVerdict.decide(
            !stack.isEmpty(),
            choiceOf(candidates(stack), chosen),
            allowance(altar.survey(level)),
            purse.isFree() ? chosen.size() : altar.blankCarriers(level, chosen),
            priceOf(purse, chosen));
    }

    /**
     * What the item carries and what was picked out of it, as the verdict wants it.
     *
     * <p><b>Shared with the screen, which is the whole reason it is public.</b> The client draws the sentence
     * the server will act on, and the only way to guarantee those are the same sentence is for both to build
     * the decision's inputs here. A screen that counted its own takeables would be a second implementation of
     * the rule, and the two would diverge on the first edge case either of them learned about.
     */
    public static ExtractionVerdict.Choice choiceOf(List<Candidate> all, List<Candidate> chosen) {
        return new ExtractionVerdict.Choice(
            all.size(),
            (int) all.stream().filter(Candidate::takeable).count(),
            chosen.size(),
            chosen.stream().anyMatch(Candidate::curse),
            chosen.stream().anyMatch(Candidate::overCap),
            all.stream().anyMatch(Candidate::curse),
            all.stream().anyMatch(Candidate::overCap));
    }

    /** What this selection costs against what the purse holds. Shared with the screen, for the same reason. */
    public static ExtractionVerdict.Price priceOf(Purse purse, List<Candidate> chosen) {
        int[] levels = chosen.stream().mapToInt(Candidate::level).toArray();
        return new ExtractionVerdict.Price(
            purse.essence(), purse.isFree() ? 0 : ExtractionCost.essenceForAll(levels),
            purse.experiencePoints(), purse.isFree() ? 0 : experienceFor(chosen));
    }

    /** Only aetherial-tier rows charge XP; shared by the verdict, server payment and screen. */
    public static int experienceFor(List<Candidate> chosen) {
        return chosen.stream()
            .filter(Candidate::aetherialTier)
            .mapToInt(candidate -> ExtractionCost.experienceFor(candidate.level()))
            .sum();
    }

    /**
     * Does it, or says why it did not. The stack is modified in place when the answer is
     * {@link ExtractionVerdict#ALLOWED}, and is untouched otherwise.
     *
     * <p>Each selected enchantment consumes one ordinary book from nearby book storage. The resulting enchanted
     * books are handed to the player by the menu; shelf filing is a separate, explicit Shift-right-click.
     */
    public static ExtractionVerdict perform(ServerLevel level, AltarBlockEntity altar, Purse purse,
                                            ItemStack stack, List<Candidate> chosen) {
        ExtractionVerdict verdict = verdict(level, altar, purse, stack, chosen);
        if (!verdict.allowed()) {
            return verdict;
        }

        int[] levels = chosen.stream().mapToInt(Candidate::level).toArray();
        int essenceCost = ExtractionCost.essenceForAll(levels);
        int experienceCost = experienceFor(chosen);

        // Recheck the mutable room resource immediately before taking payment. A second altar may have used a
        // book after the screen rendered its snapshot; that must be a free refusal, not a paid surprise.
        if (!purse.isFree() && altar.blankCarriers(level, chosen) < chosen.size()) {
            return ExtractionVerdict.NEEDS_BLANK_BOOKS;
        }

        // Both currencies, when owed, atomically and only now. The purse can still say no even though the
        // verdict said yes -- the balance it read is a moment old, and a tick of essence drain between the two
        // is cheap to imagine. Paying for nothing is the one outcome this whole ordering exists to prevent.
        if (!purse.take(essenceCost, experienceCost)) {
            return ExtractionVerdict.NOT_ENOUGH_ESSENCE;
        }
        complete(level, altar, stack, chosen, purse.isFree());
        return ExtractionVerdict.ALLOWED;
    }

    /**
     * The half of {@link #perform} that happens once the price is paid: the books are consumed and the
     * enchantments come off.
     *
     * <p><b>Split out for section 3's staging</b>, where the price is taken in instalments across the ritual and
     * this runs at its end. Both callers have asked the verdict on the same tick before reaching here, so the
     * blank books are there; a shortfall is a bug and is thrown rather than papered over.
     */
    public static void complete(ServerLevel level, AltarBlockEntity altar, ItemStack stack,
                                List<Candidate> chosen) {
        complete(level, altar, stack, chosen, false);
    }

    public static void complete(ServerLevel level, AltarBlockEntity altar, ItemStack stack,
                                List<Candidate> chosen, boolean free) {
        if (!free && !altar.consumeBlankCarriers(level, chosen)) {
            throw new IllegalStateException("blank books disappeared during one extraction");
        }

        Set<Holder<Enchantment>> taken = Set.copyOf(chosen.stream().map(Candidate::enchantment).toList());
        ItemEnchantments.Mutable remaining =
            new ItemEnchantments.Mutable(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        remaining.removeIf(taken::contains);

        // Written back even when empty, never removed: removing it left a marker that made the item unable to hold
        // enchantments again. AeItemEnchantments has the whole of it.
        AeItemEnchantments.replace(stack, remaining.toImmutable());
        for (Candidate candidate : chosen) {
            AeRemovalCleanup.afterRemoving(level.registryAccess(), stack, candidate.enchantment());
        }
    }
}
