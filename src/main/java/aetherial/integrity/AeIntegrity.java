package aetherial.integrity;

import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import aetherial.registry.AeDataComponents;

/**
 * Integrity as it lives on an item stack.
 *
 * <p>The one place that knows the component exists. Everything else — backlash, the altar's refill, the
 * inventory bar, the tooltip — asks in terms of a stack and gets a number, so none of them can disagree about
 * what an absent component means.
 *
 * <p><b>Three states, not two.</b> A stack either has no pool, has one with points in it, or has one at zero.
 * An ordinary sword is the first and must stay entirely unaffected by this mod; an exhausted over-cap sword is
 * the third and is under the zero-integrity penalty. Collapsing those two into "zero" is the bug this class is
 * shaped to prevent, which is why nothing here has a default-valued read.
 *
 * <p>Every method that writes is server-side. The client receives the component through the network codec and
 * must not compute its own value — the pool is authoritative state, not a display detail.
 */
public final class AeIntegrity {
    private AeIntegrity() {}

    /** The pool on this stack, or empty when it has none. Safe on either logical side. */
    public static Optional<Integrity> on(ItemStack stack) {
        return Optional.ofNullable(stack.get(AeDataComponents.INTEGRITY.get()));
    }

    /** Whether this stack carries a pool at all. False for every ordinary item in the world. */
    public static boolean hasPool(ItemStack stack) {
        return stack.has(AeDataComponents.INTEGRITY.get());
    }

    /**
     * At zero integrity, and therefore under the zero-integrity penalty.
     *
     * <p>False for a stack with no pool, which is the distinction the whole class exists for: an ordinary item
     * is not a depleted one.
     */
    public static boolean isDepleted(ItemStack stack) {
        Integrity integrity = stack.get(AeDataComponents.INTEGRITY.get());
        return integrity != null && integrity.isDepleted();
    }

    /**
     * Gives this stack a pool of at least {@code max} points, and returns what it ends up with.
     *
     * <p>A stack that already has one is <em>widened</em>, keeping what is in it, rather than refilled. Handing
     * back a full pool as a side effect of buying a level would make the altar's repair service free, and a
     * player would find that out by accident rather than by being told. A narrower request than the existing
     * pool leaves it alone, because a pool that shrank would destroy points already paid for.
     */
    public static Integrity ensurePool(ItemStack stack, int max) {
        Integrity existing = stack.get(AeDataComponents.INTEGRITY.get());
        Integrity granted = existing == null ? Integrity.full(max)
            : existing.withMax(Math.max(existing.max(), max));
        stack.set(AeDataComponents.INTEGRITY.get(), granted);
        return granted;
    }

    /**
     * Spends up to {@code amount} points of integrity.
     *
     * @return how many points were actually spent, which is less than asked for when the pool runs out and zero
     *         when the stack has no pool. A backlash fires only on an over-cap item, which always has one, so
     *         zero here means a caller reached the wrong stack rather than that an item got away with something.
     */
    public static int spend(ItemStack stack, int amount) {
        return apply(stack, integrity -> integrity.spend(amount));
    }

    /**
     * Restores up to {@code amount} points.
     *
     * @return how many points were actually restored. <b>The altar charges essence against this number, not
     *         against what was asked for</b> — refilling a pool that is already nearly full has to cost what it
     *         gave, or a player who clicks twice pays twice for nothing.
     */
    public static int refill(ItemStack stack, int amount) {
        return apply(stack, integrity -> integrity.refill(amount));
    }

    /**
     * Takes the pool off entirely, for when the last borrowed level leaves an item.
     *
     * <p>Removal rather than a full refill: an item with no over-cap levels has nothing to be unstable about,
     * and leaving an inert pool behind would draw a bar on an ordinary item forever.
     */
    public static void clear(ItemStack stack) {
        stack.remove(AeDataComponents.INTEGRITY.get());
    }

    /** Applies a change and reports the size of it, so callers need neither to re-read nor to subtract. */
    private static int apply(ItemStack stack, java.util.function.UnaryOperator<Integrity> change) {
        Integrity before = stack.get(AeDataComponents.INTEGRITY.get());
        if (before == null) {
            return 0;
        }
        Integrity after = change.apply(before);
        stack.set(AeDataComponents.INTEGRITY.get(), after);
        return Math.abs(after.current() - before.current());
    }
}
