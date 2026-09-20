package aetherial.enchant;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import aetherial.registry.AeDataComponents;

/**
 * The Unbreaking-X seal as it lives on an item stack.
 *
 * <p>The one place that knows both vanilla's {@code unbreakable} component and this mod's {@code sealed_damage}
 * exist, so nothing else has to keep the pair consistent. {@link UnbreakableSeal} holds the arithmetic; this
 * holds the component writes and the one rule that is not arithmetic — <b>the mod only ever removes an
 * {@code unbreakable} it put there itself.</b>
 *
 * <p>26.2 signatures, verified against decompiled sources rather than remembered: {@code DataComponents.DAMAGE}
 * and {@code MAX_DAMAGE} are {@code DataComponentType<Integer>}, and <b>{@code DataComponents.UNBREAKABLE} is
 * {@code DataComponentType<Unit>}</b> — the 1.21-era {@code Unbreakable} record with its {@code show_in_tooltip}
 * field is gone, and tooltip visibility now lives in {@code tooltip_display}.
 *
 * <p>Every method here writes, so every method is server-side. The client sees the result through vanilla's own
 * components, which sync themselves.
 */
public final class AeUnbreakable {
    private AeUnbreakable() {}

    /** Whether this stack's unbreakability was granted by the altar, and is therefore the altar's to revoke. */
    public static boolean isSealedByAltar(ItemStack stack) {
        return stack.has(AeDataComponents.SEALED_DAMAGE.get());
    }

    /**
     * Seals a stack: remembers its damage, repairs it to full, and makes it genuinely unbreakable.
     *
     * <p>Returns whether anything changed, so a caller taking payment can tell a no-op from a seal.
     *
     * <p><b>A stack that is already unbreakable is left entirely alone</b>, seal and all. If something else made
     * it unbreakable, there is nothing here to grant and — more importantly — nothing that would be honest to
     * revoke later: writing a seal over it would mean a future extraction stripped somebody else's property and
     * handed back damage the item had not taken. Doing nothing costs the player the free repair in a case they
     * reached by having an already-unbreakable item, which is the cheaper of the two mistakes by a long way.
     */
    public static boolean seal(ItemStack stack) {
        if (stack.has(DataComponents.UNBREAKABLE) || isSealedByAltar(stack)) {
            return false;
        }
        if (!stack.isDamageableItem()) {
            // Nothing to make unbreakable. Not an error: the altar may raise Unbreaking on an item the
            // widenings let it go on, and section 7 is explicit that legal and functional are different
            // questions everywhere here.
            return false;
        }

        stack.set(AeDataComponents.SEALED_DAMAGE.get(), stack.getDamageValue());
        stack.setDamageValue(0);
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return true;
    }

    /**
     * Lifts the seal: takes the unbreakability back and returns the item as worn as it was when it was sealed.
     *
     * <p>Returns whether anything changed. <b>Does nothing to a stack this mod did not seal</b>, which is the
     * point of storing the damage at all — the component's presence is the signature, not the number.
     *
     * <p>The damage goes back before the {@code unbreakable} component comes off rather than after. Both orders
     * end in the same stack, but this one never leaves a frame in which the item is breakable and still at zero
     * damage, which is the state a listener watching component changes would read as "somebody just repaired
     * this".
     */
    public static boolean unseal(ItemStack stack) {
        Integer sealed = stack.get(AeDataComponents.SEALED_DAMAGE.get());
        if (sealed == null) {
            return false;
        }

        stack.setDamageValue(UnbreakableSeal.restoredDamage(sealed, stack.getMaxDamage()));
        stack.remove(DataComponents.UNBREAKABLE);
        stack.remove(AeDataComponents.SEALED_DAMAGE.get());
        return true;
    }
}
