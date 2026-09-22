package aetherial.extract;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import aetherial.block.AltarBlockEntity;
import aetherial.enchant.OverCap;
import aetherial.essence.AeEssence;
import aetherial.library.AeLibrary;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * Section 5's extraction, as it happens in a world: enchantments come off an item and go into the library, and
 * the player pays in essence and experience.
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
 * <p><b>Both prices are taken before anything is removed, and the whole ritual is refused if either cannot
 * be.</b> The alternative — strip first, charge after — leaves a player who ran out of essence between the two
 * with an item that lost its enchantments for free. The order here makes that state unreachable rather than
 * unlikely.
 *
 * <p><b>The room decides how many come off at once.</b> Section 14 gives the Unbinding Stone extraction, and
 * its count — not its presence — is what sets the batch: {@code steps(UNBINDING_STONE)}, the same whole-steps
 * curve Braziers use for over-cap depth. One clear stone is one enchantment per ritual, so the role means
 * something from the first block placed and keeps meaning something after the fourth.
 *
 * <p>Server side throughout. It spends a player's banked essence and their experience and rewrites an item's
 * components, none of which a client may decide.
 */
public final class AeExtraction {
    private AeExtraction() {}

    /**
     * One enchantment an item is carrying, as the altar's screen needs to show it.
     *
     * @param enchantment the holder, so the caller can name it and so {@link #perform} can remove exactly it.
     * @param level       the level on the item, which is what the library will store and what the price reads.
     * @param curse       whether it is in {@code #minecraft:curse}. Section 6's operation, not this one.
     * @param overCap     whether it sits past its own vanilla maximum. Section 5's ritual, not this one.
     */
    public record Candidate(Holder<Enchantment> enchantment, int level, boolean curse, boolean overCap) {
        /** Whether ordinary extraction can take this one at all, whatever the room and the pockets say. */
        public boolean takeable() {
            return !this.curse && !this.overCap;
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
                OverCap.depthPastCap(level, enchantment.value().getMaxLevel()) > 0));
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
    public static ExtractionVerdict verdict(ServerLevel level, AltarBlockEntity altar, ServerPlayer player,
                                            ItemStack stack, List<Candidate> chosen) {
        List<Candidate> all = candidates(stack);
        int extractable = (int) all.stream().filter(Candidate::takeable).count();

        Library library = altar.library(level);
        int libraryFree = Math.max(0, altar.libraryCapacity(level) - library.size());

        int[] levels = chosen.stream().mapToInt(Candidate::level).toArray();

        return ExtractionVerdict.decide(
            !stack.isEmpty(),
            extractable,
            chosen.size(),
            chosen.stream().anyMatch(Candidate::curse),
            chosen.stream().anyMatch(Candidate::overCap),
            allowance(altar.survey(level)),
            libraryFree,
            AeEssence.balance(player),
            ExtractionCost.essenceForAll(levels),
            ExperiencePoints.total(player.experienceLevel, player.experienceProgress),
            ExtractionCost.experienceForAll(levels));
    }

    /**
     * Does it, or says why it did not. The stack is modified in place when the answer is
     * {@link ExtractionVerdict#ALLOWED}, and is untouched otherwise.
     *
     * <p><b>The library is filed before the item is stripped</b>, and the order matters for the one case that
     * can still fail after the verdict passed: {@code AltarBlockEntity.file} refuses when the shelves are full,
     * and a room can be a shelf short of what the count said if two players are at two altars sharing one room.
     * Filing first means such a refusal costs the player nothing — the enchantment is still on their item, and
     * the price has not moved.
     */
    public static ExtractionVerdict perform(ServerLevel level, AltarBlockEntity altar, ServerPlayer player,
                                            ItemStack stack, List<Candidate> chosen) {
        ExtractionVerdict verdict = verdict(level, altar, player, stack, chosen);
        if (!verdict.allowed()) {
            return verdict;
        }

        int[] levels = chosen.stream().mapToInt(Candidate::level).toArray();
        int essenceCost = ExtractionCost.essenceForAll(levels);
        int experienceCost = ExtractionCost.experienceForAll(levels);

        List<LibraryEntry> filed = new ArrayList<>(chosen.size());
        for (Candidate candidate : chosen) {
            LibraryEntry entry = AeLibrary.entryOf(candidate.enchantment(), candidate.level());
            if (!altar.file(level, entry)) {
                // Everything already filed goes back out. A partial ritual would be section 5's one forbidden
                // outcome -- substance created or destroyed without anyone paying for it (section 6) -- and a
                // player who watched two of their four enchantments vanish into a full library would be right
                // to call it a bug.
                filed.forEach(done -> altar.take(level, done));
                return ExtractionVerdict.LIBRARY_FULL;
            }
            filed.add(entry);
        }

        // Both halves of the price, and only now. spend() is the one that can still say no -- the balance is
        // read on the client for the panel and on the server for this, and a tick of essence drain between the
        // two is cheap to imagine. Experience is taken second because it cannot refuse.
        if (!AeEssence.spend(player, essenceCost)) {
            filed.forEach(done -> altar.take(level, done));
            return ExtractionVerdict.NOT_ENOUGH_ESSENCE;
        }
        player.giveExperiencePoints(-experienceCost);

        Set<Holder<Enchantment>> taken = Set.copyOf(chosen.stream().map(Candidate::enchantment).toList());
        ItemEnchantments.Mutable remaining =
            new ItemEnchantments.Mutable(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        remaining.removeIf(taken::contains);

        // An item whose last enchantment was pulled loses the component rather than keeping an empty one, so it
        // stops reading as enchanted -- no glint, and no empty tooltip section. ItemEnchantments.EMPTY is not
        // the same thing to the rest of the game as no component at all.
        ItemEnchantments left = remaining.toImmutable();
        if (left.isEmpty()) {
            stack.remove(DataComponents.ENCHANTMENTS);
        } else {
            stack.set(DataComponents.ENCHANTMENTS, left);
        }
        return ExtractionVerdict.ALLOWED;
    }
}
