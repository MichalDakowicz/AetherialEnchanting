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
import aetherial.library.AeLibrary;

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
 *   <li><b>With room on the shelves, Mending is filed</b> the moment the seal is written.
 *   <li><b>Without room, it stays on the item, inactive</b> — owed rather than lost. It is inactive by
 *       construction, not by a rule of this mod's: vanilla's Mending only ever repairs an item that is damaged,
 *       and an unbreakable item never is.
 *   <li><b>Owed Mending comes off later for free</b>, from the altar's Extraction tab, and goes to a shelf once
 *       there is room. Free because the seal already paid for it; to a shelf because that is where the seal would
 *       have put it.
 * </ul>
 *
 * <p><b>The free removal needs no Unbinding Stone and no blank book</b>, and that is this class reading the answer
 * rather than adding to it. It finishes the seal's own filing, which needed neither: a room built for raising
 * Unbreaking — pedestals and Braziers — must be able to complete what its own rite began, and a stone required
 * only for this would be a toll on a debt.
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
     * Called the moment a seal is written. Files Mending if there is room, or leaves it owed.
     *
     * <p>The item arrives already sealed. Nothing is charged here: the seal's rite paid for everything.
     */
    public static Outcome onSeal(ServerLevel level, AltarBlockEntity altar, ItemStack sealed) {
        Optional<Holder<Enchantment>> mending = mending(sealed);
        if (mending.isEmpty() || !AeUnbreakable.isSealedByAltar(sealed)) {
            return Outcome.NONE;
        }
        return strip(level, altar, sealed, mending.get()) ? Outcome.FILED : Outcome.OWED;
    }

    /**
     * The free removal, later. Files owed Mending into a shelf, or does nothing when the shelves are still full.
     *
     * @return whether it came off. False leaves the item exactly as it was.
     */
    public static boolean fileOwed(ServerLevel level, AltarBlockEntity altar, ItemStack stack) {
        Optional<Holder<Enchantment>> mending = mending(stack);
        return mending.isPresent() && isOwed(stack, mending.get()) && strip(level, altar, stack, mending.get());
    }

    /** Files first and removes only once filed, so a full library leaves Mending exactly where it was. */
    private static boolean strip(ServerLevel level, AltarBlockEntity altar, ItemStack stack,
                                 Holder<Enchantment> mending) {
        ItemEnchantments carried = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!altar.file(level, AeLibrary.entryOf(mending, carried.getLevel(mending)))) {
            return false;
        }
        ItemEnchantments.Mutable remaining = new ItemEnchantments.Mutable(carried);
        remaining.removeIf(held -> held.equals(mending));
        EnchantmentHelper.setEnchantments(stack, remaining.toImmutable());
        AeRemovalCleanup.afterRemoving(level.registryAccess(), stack, mending);
        return true;
    }

    private static Optional<Holder<Enchantment>> mending(ItemStack stack) {
        return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).keySet().stream()
            .filter(holder -> holder.is(Enchantments.MENDING))
            .findFirst();
    }
}
