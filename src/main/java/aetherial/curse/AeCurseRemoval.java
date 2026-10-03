package aetherial.curse;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import aetherial.AeConfig;
import aetherial.block.AltarBlockEntity;
import aetherial.enchant.AeItemEnchantments;
import aetherial.enchant.AeRemovalCleanup;
import aetherial.extract.AeExtraction;
import aetherial.extract.Purse;
import aetherial.library.AeLibrary;
import aetherial.library.Library;
import aetherial.ritual.AeRitualDice;
import aetherial.ritual.RitualRisk;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * Section 6's forced curse removal, as it happens in a world.
 *
 * <p>Vanilla's grindstone strips every enchantment and leaves the curses behind, so "a way to grind off curses"
 * is a real gap — and section 6's answer is not a new mechanic but <b>the instability system pointed
 * backwards</b>. Everywhere else the mod is about power that resists being held; here it is a curse that
 * resists being taken.
 *
 * <h2>Three outcomes, not two</h2>
 *
 * <p>The ritual succeeds, or it fails, or it fails and the curse is locked on for ever. The third is the
 * harshest thing anywhere in this mod and section 6 says so on purpose: a curse should be something a player is
 * genuinely afraid of rather than a chore with a known price. {@link CurseRemoval} carries why the lock is
 * conditional on the failure rather than independent of it.
 *
 * <p><b>Both bad outcomes keep the price</b>, following section 5's pattern, which section 6 names explicitly:
 * <i>failure follows the pattern established for over-cap extraction — resources are lost, the item is not.</i>
 * The item is not lost even when the curse locks; what is lost is the possibility of ever removing it.
 *
 * <h2>The order, which is section 5's and is load-bearing for the same reasons</h2>
 *
 * <ol>
 *   <li><b>Decide</b> against the real world, never against the check a client made a round trip ago.
 *   <li><b>Take the price.</b> The purse can still refuse though the verdict passed.
 *   <li><b>Roll to fail</b>, and only then <b>roll to lock</b>.
 *   <li><b>Only on a win, deliver the curse</b> to its fate — a shelf, or a book consumed from Book Storage. The
 *       verdict checked the destination on the same tick; {@link #complete} says why it is no longer reserved.
 * </ol>
 *
 * <p>Rolling before paying would make a failed ritual free, which is a free retry and therefore no ritual at
 * all — the argument is written out in {@code AeOverCapExtraction} and is not repeated here.
 *
 * <h2>The lock is disablable, and that is a requirement rather than a courtesy</h2>
 *
 * <p>Section 6: not every server or player wants a permanent-loss outcome, and this one is severe enough that
 * forcing it would cost the mod users. {@code AeConfig.permanentCurseLock} is the key, and turning it off
 * leaves everything else about the ritual alone — it still fails, and a failure still keeps the price. So a
 * world can be flipped either way at any point without an item on it becoming invalid.
 *
 * <p>Server side throughout. The pockets arrive as a {@link Purse} for the reason {@code AeExtraction}'s
 * javadoc gives at length.
 */
public final class AeCurseRemoval {
    private AeCurseRemoval() {}

    /**
     * What happened.
     *
     * @param verdict   why it was refused, or {@link CurseVerdict#ALLOWED} when it ran.
     * @param ran       whether the price was taken and the dice thrown.
     * @param succeeded whether the curse came off.
     * @param locked    whether the failure was the permanent one. Never true unless {@code ran} is true and
     *                  {@code succeeded} is false — a lock is a kind of failure, not a third roll.
     * @param minted    the cursed book a {@link CurseFate#TO_BOOK} purge produced, or empty for every other
     *                  outcome. <b>Handed back rather than given</b>, and that is the {@link Purse} seam again:
     *                  putting a stack into an inventory needs a {@code ServerPlayer}, and an operation typed
     *                  on one would be an operation no gametest could reach — the 26.2 synced-attachment trap
     *                  in the API notes. {@code AltarMenu} does the giving, where a real player already is.
     */
    public record Result(CurseVerdict verdict, boolean ran, boolean succeeded, boolean locked, ItemStack minted) {
        private static Result refused(CurseVerdict verdict) {
            return new Result(verdict, false, false, false, ItemStack.EMPTY);
        }
    }

    /** Every curse on the stack, locked or not — a locked one is listed so the player can be told why. */
    public static List<AeExtraction.Candidate> candidates(ItemStack stack) {
        return AeExtraction.candidates(stack).stream().filter(AeExtraction.Candidate::curse).toList();
    }

    /**
     * What the item carries and what was picked out of it, as the verdict wants it.
     *
     * <p>Shared with the screen, for the reason the other two operations' equivalents are: the client draws the
     * sentence the server will act on, and the only way to guarantee those are the same sentence is for both to
     * build the decision's inputs in one place. <b>The locked check needs the stack</b>, which is why this one
     * takes it where the others take only lists.
     */
    public static CurseVerdict.Choice choiceOf(ItemStack stack, List<AeExtraction.Candidate> all,
                                               List<AeExtraction.Candidate> chosen) {
        return new CurseVerdict.Choice(
            (int) all.stream().filter(AeExtraction.Candidate::curse).count(),
            chosen.size(),
            (int) chosen.stream().filter(AeExtraction.Candidate::curse).count(),
            chosen.stream().anyMatch(candidate -> AeCurseLock.isLocked(stack, candidate.enchantment())));
    }

    /** What a purge stakes against what the purse holds. Flat — {@link CurseRemoval} says why. */
    public static CurseVerdict.Price priceOf(Purse purse, List<AeExtraction.Candidate> chosen) {
        int rituals = chosen.size();
        return new CurseVerdict.Price(
            purse.essence(), purse.isFree() ? 0 : CurseRemoval.ESSENCE * rituals,
            purse.experiencePoints(), purse.isFree() ? 0 : CurseRemoval.EXPERIENCE * rituals);
    }

    /** Whether the altar will attempt it, and why not. */
    public static CurseVerdict verdict(ServerLevel level, AltarBlockEntity altar, Purse purse, ItemStack stack,
                                       List<AeExtraction.Candidate> chosen, CurseFate fate) {
        RoomSurvey room = altar.survey(level);
        Library library = altar.library(level);

        return CurseVerdict.decide(
            !stack.isEmpty(),
            choiceOf(stack, AeExtraction.candidates(stack), chosen),
            fate,
            room.steps(ComponentRole.WARDING_OBELISK),
            Math.max(0, altar.libraryCapacity(level) - library.size()),
            purse.isFree() ? chosen.size() : altar.blankBooks(level),
            priceOf(purse, chosen));
    }

    /**
     * Runs it, or says why it did not.
     *
     * <p>The stack is modified when the purge succeeds — the curse comes off — and also when it fails
     * <i>permanently</i>, since the lock has to be written somewhere. An ordinary failure leaves it untouched.
     */
    public static Result perform(ServerLevel level, AltarBlockEntity altar, Purse purse, ItemStack stack,
                                 List<AeExtraction.Candidate> chosen, CurseFate fate) {
        CurseVerdict verdict = verdict(level, altar, purse, stack, chosen, fate);
        if (!verdict.allowed()) {
            return Result.refused(verdict);
        }

        // One, by CurseVerdict.ONE_AT_A_TIME. Read as the first rather than asserted on: a verdict that let two
        // through would be a bug in the verdict, and failing here would report it as a crash.
        AeExtraction.Candidate candidate = chosen.getFirst();
        int obeliskSteps = altar.survey(level).steps(ComponentRole.WARDING_OBELISK);

        if (!purse.take(CurseRemoval.ESSENCE, CurseRemoval.EXPERIENCE)) {
            return Result.refused(CurseVerdict.NOT_ENOUGH_ESSENCE);
        }
        return complete(level, altar, stack, candidate, fate, obeliskSteps, purse.isFree());
    }

    /**
     * The half of {@link #perform} that happens once the price is paid: both rolls, and on a win the curse's fate.
     *
     * <p><b>Split out for section 3's staging</b>, where the price is taken in instalments across the ritual and
     * this runs at its end, against the Obelisk count the player was shown the odds for.
     *
     * <p><b>The destination is not reserved in advance any more</b>, and it used to be: the curse was filed before
     * the stake was placed and taken back out on a failure. That was a guard against a shelf filling up between
     * the verdict and the write, and it was never reachable — both happen on one server tick. Under staging it
     * became a hazard instead: a curse sitting on a shelf for the length of a ritual is a curse a broken shelf
     * drops as a book while it is still on the helmet. Every caller asks the verdict, which checks the room for
     * the destination, on the same tick as this; a destination missing here is a bug and is thrown.
     */
    public static Result complete(ServerLevel level, AltarBlockEntity altar, ItemStack stack,
                                  AeExtraction.Candidate candidate, CurseFate fate, int obeliskSteps) {
        return complete(level, altar, stack, candidate, fate, obeliskSteps, false);
    }

    public static Result complete(ServerLevel level, AltarBlockEntity altar, ItemStack stack,
                                  AeExtraction.Candidate candidate, CurseFate fate, int obeliskSteps, boolean free) {
        if (RitualRisk.fails(CurseRemoval.failureChance(obeliskSteps), AeRitualDice.of(level).getAsDouble())) {
            // The second roll, and only here. A lock is a failure that held rather than an outcome of its own,
            // which is what makes "very small" true by construction -- the unconditional odds are the product
            // of two fractions. CurseRemoval carries the whole argument.
            boolean locked = AeConfig.permanentCurseLock()
                && RitualRisk.fails(
                    CurseRemoval.lockChanceGivenFailure(obeliskSteps, AeConfig.curseLockChance()),
                    AeRitualDice.of(level).getAsDouble());
            if (locked) {
                AeCurseLock.lock(stack, candidate.enchantment());
            }
            return new Result(CurseVerdict.ALLOWED, true, false, locked, ItemStack.EMPTY);
        }

        // Filed before the curse comes off rather than after, so that the one way this can go wrong -- a bug that
        // let the shelves fill between the verdict and here -- throws with the curse still on the item instead of
        // with it on nothing.
        if (fate.needsLibrarySpace()
                && !altar.file(level, AeLibrary.entryOf(candidate.enchantment(), candidate.level()))) {
            throw new IllegalStateException("library filled up during one curse removal");
        }

        ItemEnchantments.Mutable remaining =
            new ItemEnchantments.Mutable(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        remaining.removeIf(held -> held.equals(candidate.enchantment()));

        // Written back even when empty, never removed -- see AeItemEnchantments for what removing it did.
        AeItemEnchantments.replace(stack, remaining.toImmutable());
        AeRemovalCleanup.afterRemoving(level.registryAccess(), stack, candidate.enchantment());

        // Minted only now, after the roll is won -- a book handed over before the dice would be a curse that
        // existed twice for as long as the failure branch took to undo it, and undoing a stack already in a
        // player's hand is not something this class can do.
        //
        // Vanilla's own helper, and vanilla's own item: EnchantmentHelper.createBook writes through
        // ItemStack.enchant, which routes to STORED_ENCHANTMENTS on an ENCHANTED_BOOK rather than to
        // ENCHANTMENTS. That is what makes the book cargo rather than a cursed book that curses its holder --
        // and it is why section 4's "transport format" needs no item of this mod's own.
        ItemStack minted = fate == CurseFate.TO_BOOK
            ? EnchantmentHelper.createBook(new EnchantmentInstance(candidate.enchantment(), candidate.level()))
            : ItemStack.EMPTY;
        if (!free && !minted.isEmpty() && !altar.consumeBlankBooks(level, 1)) {
            throw new IllegalStateException("blank book disappeared during one curse removal");
        }
        return new Result(CurseVerdict.ALLOWED, true, true, false, minted);
    }
}
