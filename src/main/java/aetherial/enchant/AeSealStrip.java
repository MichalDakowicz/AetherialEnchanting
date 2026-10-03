package aetherial.enchant;

import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import aetherial.block.AltarBlockEntity;
import aetherial.extract.AeExtraction;
import aetherial.library.AeLibrary;
import aetherial.library.LibraryEntry;

/**
 * Still-open 27, answered: <b>sealing an item unbreakable takes its Mending off and files it into the library.</b>
 *
 * <p>An unbreakable item has nothing for Mending to mend, so the two on one item are an enchantment slot spent on
 * nothing — and Mending is the one enchantment worth the most in a library. The user settled every branch of it
 * (2026-09-24):
 *
 * <ul>
 *   <li><b>Only at the seal</b>, when Unbreaking reaches its declared ceiling and becomes vanilla's own
 *       {@code unbreakable} — not at every step of Unbreaking. Below the seal the item still wears, and Mending
 *       still earns its place.
 *   <li><b>With room on the shelves and a blank book in Book Storage, Mending is filed</b> the moment the seal
 *       is written, and the book is spent — a shelf holds real books, so filing one uses one.
 *   <li><b>Otherwise it stays on the item, inactive</b> — owed rather than lost. It is inactive by construction,
 *       not by a rule of this mod's: vanilla's Mending only ever repairs an item that is damaged, and an
 *       unbreakable item never is.
 *   <li><b>Owed Mending comes off later for free</b>, from the altar's Extraction tab, and goes to a shelf.
 *       Free means no essence and no experience. <b>It needs an Unbinding Stone and a blank book</b>, as any
 *       extraction does.
 * </ul>
 *
 * <p><b>That last requirement corrects this class's first version</b>, which asked for neither on the grounds that
 * the removal only finished the seal's own filing. The user overruled it: taking an enchantment off an item is
 * extraction, and extraction has its stone and its book whatever it costs. {@link MendingFiling} holds both rules.
 *
 * <p><b>"Owed" is derived, never stored</b>: an item sealed by the altar and still carrying Mending owes it. The
 * alternative, a marker written when the filing failed, would be a second fact that can disagree with the first —
 * an item that later had Mending put back by a command, or had the marker stripped, would be wrong in one
 * direction or the other. The seal's own marker is already the signature that the altar made it unbreakable.
 */
public final class AeSealStrip {
    /** What the seal did with the item's Mending. */
    public enum Outcome {
        /** Nothing to do: no seal was written, or the item carried no Mending. */
        NONE,
        /** Mending came off and went to a shelf. */
        FILED,
        /** Mending stayed on the sealed item, because the shelves had no room. */
        OWED
    }

    private AeSealStrip() {}

    /** Whether this enchantment on this stack is Mending a seal still owes the library. */
    public static boolean isOwed(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.MENDING) && AeUnbreakable.isSealedByAltar(stack)
            && stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(enchantment) > 0;
    }

    /**
     * Whether inscribing this would write the seal on an item that carries Mending — what the Inscription page
     * warns about before the player commits.
     *
     * <p>Mirrors the two conditions the seal itself checks: Unbreaking reaching its ceiling, and an item the seal
     * can actually be written on — damageable, and not already unbreakable for this reason or any other.
     */
    public static boolean sealWouldStrip(RegistryAccess access, ItemStack target, Holder<Enchantment> enchantment,
                                         int level) {
        return enchantment.is(Enchantments.UNBREAKING)
            && !target.is(Items.BOOK) && !target.is(Items.ENCHANTED_BOOK)
            && target.isDamageableItem() && !target.has(DataComponents.UNBREAKABLE)
            && !AeUnbreakable.isSealedByAltar(target)
            && UnbreakableSeal.sealsAt(level, enchantment.value().getMaxLevel(),
                AeCeilings.ceilingFor(access, enchantment))
            && mending(target).isPresent();
    }

    /**
     * Called the moment a seal is written. Files Mending when a shelf has room and a blank book is stocked, or
     * leaves it owed.
     *
     * <p>The item arrives already sealed. Nothing else is charged here: the seal's rite paid for itself.
     */
    public static Outcome onSeal(ServerLevel level, AltarBlockEntity altar, ItemStack sealed) {
        return onSeal(level, altar, sealed, false);
    }

    public static Outcome onSeal(ServerLevel level, AltarBlockEntity altar, ItemStack sealed, boolean free) {
        Optional<Holder<Enchantment>> mending = mending(sealed);
        if (mending.isEmpty() || !AeUnbreakable.isSealedByAltar(sealed)) {
            return Outcome.NONE;
        }
        MendingFiling filing = MendingFiling.atSeal(free ? 1 : altar.blankBooks(level), roomLeft(level, altar));
        return filing.files() && strip(level, altar, sealed, mending.get(), free) ? Outcome.FILED : Outcome.OWED;
    }

    /** The free removal's verdict against this room, for the server and for a test. */
    public static MendingFiling removalVerdict(ServerLevel level, AltarBlockEntity altar, ItemStack stack) {
        return removalVerdict(level, altar, stack, false);
    }

    public static MendingFiling removalVerdict(ServerLevel level, AltarBlockEntity altar, ItemStack stack, boolean free) {
        Optional<Holder<Enchantment>> mending = mending(stack);
        return MendingFiling.removal(mending.isPresent() && isOwed(stack, mending.get()),
            AeExtraction.allowance(altar.survey(level)), free ? 1 : altar.blankBooks(level), roomLeft(level, altar));
    }

    /**
     * The free removal, later: files owed Mending into a shelf, spending a blank book and nothing else.
     *
     * @return the verdict. Anything but {@link MendingFiling#FILES} leaves the item and the room exactly as they were.
     */
    public static MendingFiling fileOwed(ServerLevel level, AltarBlockEntity altar, ItemStack stack) {
        return fileOwed(level, altar, stack, false);
    }

    public static MendingFiling fileOwed(ServerLevel level, AltarBlockEntity altar, ItemStack stack, boolean free) {
        MendingFiling verdict = removalVerdict(level, altar, stack, free);
        if (!verdict.files()) {
            return verdict;
        }
        return strip(level, altar, stack, mending(stack).orElseThrow(), free) ? MendingFiling.FILES : MendingFiling.LIBRARY_FULL;
    }

    private static int roomLeft(ServerLevel level, AltarBlockEntity altar) {
        return Math.max(0, altar.libraryCapacity(level) - altar.library(level).size());
    }

    /**
     * Files first, then spends the book, and removes Mending only once both are done — so a shelf or a book that
     * vanished between the verdict and here leaves Mending exactly where it was, with nothing spent.
     */
    private static boolean strip(ServerLevel level, AltarBlockEntity altar, ItemStack stack,
                                 Holder<Enchantment> mending, boolean free) {
        ItemEnchantments carried = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        LibraryEntry entry = AeLibrary.entryOf(mending, carried.getLevel(mending));
        if (!altar.file(level, entry)) {
            return false;
        }
        if (!free && !altar.consumeBlankBooks(level, 1)) {
            altar.take(level, entry);
            return false;
        }
        ItemEnchantments.Mutable remaining = new ItemEnchantments.Mutable(carried);
        remaining.removeIf(held -> held.equals(mending));
        AeItemEnchantments.replace(stack, remaining.toImmutable());
        AeRemovalCleanup.afterRemoving(level.registryAccess(), stack, mending);
        return true;
    }

    private static Optional<Holder<Enchantment>> mending(ItemStack stack) {
        return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).keySet().stream()
            .filter(holder -> holder.is(Enchantments.MENDING))
            .findFirst();
    }
}
