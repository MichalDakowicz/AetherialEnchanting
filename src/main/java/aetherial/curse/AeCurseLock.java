package aetherial.curse;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import aetherial.registry.AeDataComponents;

/**
 * Section 6's permanent lock, as it sits on a stack. The only class that touches the component.
 *
 * <p>The same arrangement {@code AeIntegrity} has with the integrity pool and {@code AeUnbreakable} has with
 * the seal, and for the same reason: a component read and written from four places is one whose invariants live
 * in four places.
 *
 * <p><b>Absence means "nothing is locked", and that is the only default there is.</b> An item that has never
 * been to an altar, one whose purges all succeeded and one whose purges all failed without locking are the same
 * item as far as this is concerned — which is right, because a lock is a thing that happened rather than a
 * property an item was born with.
 */
public final class AeCurseLock {
    private AeCurseLock() {}

    /** The ids of every curse locked onto this stack. Empty for almost every item in a world. */
    public static List<String> locked(ItemStack stack) {
        return stack.getOrDefault(AeDataComponents.LOCKED_CURSES.get(), List.of());
    }

    /** Whether this particular enchantment is locked onto this particular stack. */
    public static boolean isLocked(ItemStack stack, Holder<Enchantment> enchantment) {
        return idOf(enchantment).map(id -> locked(stack).contains(id)).orElse(false);
    }

    /**
     * Locks one curse onto the stack for good.
     *
     * <p><b>Idempotent, and appends rather than replaces.</b> An item can carry several curses and each is
     * pulled by its own ritual; a write that replaced the list would mean the second lock silently freed the
     * first, which is a bug a player would experience as the mod forgetting the worst thing that ever happened
     * to their gear.
     *
     * <p>An enchantment with no registry key is <b>not</b> locked and the ritual is simply allowed to have
     * failed. That can only happen to an unregistered holder, which nothing in a running world produces; making
     * it a silent no-op rather than a throw means the one impossible case costs a player a ritual price instead
     * of crashing their server.
     */
    public static void lock(ItemStack stack, Holder<Enchantment> enchantment) {
        idOf(enchantment).ifPresent(id -> {
            List<String> already = locked(stack);
            if (already.contains(id)) {
                return;
            }
            List<String> next = new ArrayList<>(already);
            next.add(id);
            stack.set(AeDataComponents.LOCKED_CURSES.get(), List.copyOf(next));
        });
    }

    private static Optional<String> idOf(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(key -> key.identifier().toString());
    }
}
