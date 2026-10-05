package aetherial.extract;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import aetherial.block.AltarBlockEntity;
import aetherial.enchant.AeItemEnchantments;
import aetherial.enchant.AeRemovalCleanup;
import aetherial.ritual.AeRitualDice;
import aetherial.ritual.RitualRisk;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * Section 5's <b>over-cap extraction ritual</b>, as it happens in a world: one borrowed level comes off an
 * item onto an enchanted transport book, for several times an ordinary price, and it can fail.
 *
 * <p>Ordinary extraction has refused an over-cap level since it was written, naming this operation as the door
 * to use instead. This is that door.
 *
 * <h2>What failure costs, and what it must never cost</h2>
 *
 * <p>Section 5 is exact: <b>on failure nothing is removed and nothing is destroyed; the player loses the XP and
 * essence the ritual cost, and that is all.</b> Both halves are requirements. Losing the price is what makes it
 * a gamble at all — a ritual that refunded on failure would be a slow success — and the item coming through
 * untouched is what makes it a gamble a player will actually take. The section says so in as many words: <i>it
 * is a gamble the player can afford to lose, so they will actually take it.</i>
 *
 * <h2>The order, which is the whole of the correctness</h2>
 *
 * <p>Four things can go wrong and only one of them is meant to, so the sequence is built so that the other
 * three are unreachable rather than unlikely:
 *
 * <ol>
 *   <li><b>Decide</b>, against the real world. The screen's verdict was reached on a client's copy of it one
 *       network round trip ago, and a write path that trusts that is the shape of every duplication exploit
 *       ever shipped.
 *   <li><b>Verify a blank book</b> is available. A stale screen snapshot must be a free refusal.
 *   <li><b>Take the price.</b> The purse can still refuse though the verdict passed.
 *   <li><b>Roll.</b> Only now, with the price taken. Failure keeps the payment and the blank book; success
 *       consumes the book and returns it loaded with the enchantment.
 * </ol>
 *
 * <p><b>Rolling last is not cosmetic.</b> Rolling first and paying after would mean a failed roll followed by a
 * purse that refuses — a ritual that failed and cost nothing, which is a free retry and therefore no gamble at
 * all. Every ordering that is not this one leaks somewhere.
 *
 * <h2>One at a time</h2>
 *
 * <p>The Unbinding Stone's count is ordinary extraction's batch rule and buys nothing here;
 * {@link OverCapVerdict#ONE_AT_A_TIME} carries the argument. In short: a batch is either one roll deciding four
 * of the most expensive prices in the mod, or four rolls producing a partial outcome, and section 5 forbids the
 * second outright.
 *
 * <p>Server side throughout, and the pockets arrive as a {@link Purse} for the reason {@code AeExtraction}'s
 * javadoc gives at length — reading essence off a mock server player throws at 26.2, and <i>a refusal costs
 * nothing</i> is the property most worth a gametest.
 */
public final class AeOverCapExtraction {
    private AeOverCapExtraction() {}

    /**
     * What happened, which is more than a verdict can say.
     *
     * <p>A refusal, a failure and a success are three outcomes and an enum of refusals can only name one of
     * them. Collapsing "the altar would not" and "the altar did and the roll lost" into one value would be the
     * mod telling a player who has just spent several hundred essence that nothing happened.
     *
     * @param verdict   why it was refused, or {@link OverCapVerdict#ALLOWED} when it ran.
     * @param ran       whether the price was taken and the dice thrown.
     * @param succeeded whether the enchantment moved. False and {@code ran} true is section 5's failure.
     * @param chance    the failure chance the roll was taken against, for a surface that wants to say what the
     *                  odds were. Zero when nothing was rolled.
     */
    public record Result(OverCapVerdict verdict, boolean ran, boolean succeeded, double chance) {
        private static Result refused(OverCapVerdict verdict) {
            return new Result(verdict, false, false, 0.0);
        }
    }

    /** Everything on the stack this ritual could move: over-cap, and not a curse. */
    public static List<AeExtraction.Candidate> candidates(ItemStack stack) {
        return AeExtraction.candidates(stack).stream().filter(AeExtraction.Candidate::ritualable).toList();
    }

    /**
     * How likely this selection is to fail in this room.
     *
     * <p><b>Shared with the screen, which is the whole reason it is public.</b> The odds a player reads before
     * they commit have to be the odds the server rolls against, and the only way to guarantee that is for both
     * to come through here. A screen that computed its own would be a second implementation of a number the
     * player is being asked to bet on.
     */
    public static double failureChance(RoomSurvey room, List<AeExtraction.Candidate> chosen) {
        int depth = chosen.stream().mapToInt(AeExtraction.Candidate::depth).max().orElse(0);
        return RitualRisk.failureChance(depth, room.steps(ComponentRole.AMBIENCE));
    }

    /**
     * What the item carries and what was picked out of it, as the verdict wants it.
     *
     * <p>Shared with the screen for the reason {@code AeExtraction.choiceOf} is: the client draws the sentence
     * the server will act on, and the only way to guarantee those are the same sentence is for both to build
     * the decision's inputs in one place.
     */
    public static OverCapVerdict.Choice choiceOf(List<AeExtraction.Candidate> all,
                                                 List<AeExtraction.Candidate> chosen) {
        return new OverCapVerdict.Choice(
            (int) all.stream().filter(AeExtraction.Candidate::ritualable).count(),
            chosen.size(),
            (int) chosen.stream().filter(AeExtraction.Candidate::ritualable).count(),
            chosen.stream().anyMatch(AeExtraction.Candidate::curse),
            chosen.stream().mapToInt(AeExtraction.Candidate::depth).max().orElse(0));
    }

    /** What this selection stakes against what the purse holds. Shared with the screen, for the same reason. */
    public static OverCapVerdict.Price priceOf(Purse purse, List<AeExtraction.Candidate> chosen) {
        return new OverCapVerdict.Price(
            purse.essence(), purse.isFree() ? 0 : essenceFor(chosen),
            purse.experiencePoints(), purse.isFree() ? 0 : experienceFor(chosen));
    }

    /**
     * Whether the altar will attempt it, and why not.
     *
     * <p>Takes the chosen candidates rather than indices, so the answer cannot depend on a list the caller
     * built differently from the one {@link #perform} will build. Both go through
     * {@code AeExtraction.candidates}.
     */
    public static OverCapVerdict verdict(ServerLevel level, AltarBlockEntity altar, Purse purse, ItemStack stack,
                                         List<AeExtraction.Candidate> chosen) {
        RoomSurvey room = altar.survey(level);
        return OverCapVerdict.decide(
            !stack.isEmpty(),
            choiceOf(AeExtraction.candidates(stack), chosen),
            AeExtraction.allowance(room),
            room.steps(ComponentRole.BRAZIER),
            purse.isFree() ? chosen.size() : altar.blankCarriers(level, chosen),
            priceOf(purse, chosen));
    }

    /**
     * Runs it, or says why it did not. The stack is modified in place only when the ritual is both allowed and
     * successful, and is untouched in every other case.
     *
     * <p>The ordering is the class javadoc's, and each step is reversible until the one that is not.
     */
    public static Result perform(ServerLevel level, AltarBlockEntity altar, Purse purse, ItemStack stack,
                                 List<AeExtraction.Candidate> chosen) {
        OverCapVerdict verdict = verdict(level, altar, purse, stack, chosen);
        if (!verdict.allowed()) {
            return Result.refused(verdict);
        }

        // One, by OverCapVerdict.ONE_AT_A_TIME. Read as the first rather than asserted on, because a verdict
        // that let two through would be a bug in the verdict and failing here would report it as a crash.
        AeExtraction.Candidate candidate = chosen.getFirst();
        if (!purse.isFree() && altar.blankCarriers(level, chosen) <= 0) {
            return Result.refused(OverCapVerdict.NEEDS_BLANK_BOOK);
        }

        if (!purse.take(essenceFor(chosen), experienceFor(chosen))) {
            return Result.refused(OverCapVerdict.NOT_ENOUGH_ESSENCE);
        }

        return complete(level, altar, stack, candidate, failureChance(altar.survey(level), chosen), purse.isFree());
    }

    /**
     * The half of {@link #perform} that happens once the stake is paid: the roll, and on a win the move.
     *
     * <p><b>Split out for section 3's staging</b>, where the stake is taken in instalments across the ritual and
     * this runs at its end, against the odds the player was shown when they committed. Both callers asked the
     * verdict on the same tick before reaching here, so a missing blank book is a bug and is thrown.
     */
    public static Result complete(ServerLevel level, AltarBlockEntity altar, ItemStack stack,
                                  AeExtraction.Candidate candidate, double chance) {
        return complete(level, altar, stack, candidate, chance, false);
    }

    public static Result complete(ServerLevel level, AltarBlockEntity altar, ItemStack stack,
                                  AeExtraction.Candidate candidate, double chance, boolean free) {
        // And only now the dice. See the class javadoc for why this cannot move above the payment: a roll taken
        // first, followed by a purse that refuses, is a failed ritual that cost nothing -- a free retry, and
        // therefore no gamble at all.
        if (RitualRisk.fails(chance, AeRitualDice.of(level).getAsDouble())) {
            return new Result(OverCapVerdict.ALLOWED, true, false, chance);
        }

        if (!free && !altar.consumeBlankCarriers(level, List.of(candidate))) {
            throw new IllegalStateException("blank book disappeared during one over-cap extraction");
        }

        ItemEnchantments.Mutable remaining =
            new ItemEnchantments.Mutable(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        remaining.removeIf(held -> held.equals(candidate.enchantment()));

        // Written back even when empty, never removed -- see AeItemEnchantments for what removing it did.
        AeItemEnchantments.replace(stack, remaining.toImmutable());
        AeRemovalCleanup.afterRemoving(level.registryAccess(), stack, candidate.enchantment());
        return new Result(OverCapVerdict.ALLOWED, true, true, chance);
    }

    /** The essence this selection stakes. One candidate in practice; summed so the rule can be relaxed. */
    public static int essenceFor(List<AeExtraction.Candidate> chosen) {
        return chosen.stream()
            .mapToInt(candidate -> ExtractionCost.ritualEssenceFor(candidate.level(), candidate.depth()))
            .sum();
    }

    /** The experience this selection stakes, in points. */
    public static int experienceFor(List<AeExtraction.Candidate> chosen) {
        return chosen.stream()
            .mapToInt(candidate -> ExtractionCost.ritualExperienceFor(candidate.level(), candidate.depth()))
            .sum();
    }
}
