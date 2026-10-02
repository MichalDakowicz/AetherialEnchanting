package aetherial.integrity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.OverCap;

/**
 * Gives an item the pool its enchantments have earned, and takes it away when they no longer earn one.
 *
 * <p><b>The invariant this exists to make true:</b> <i>an item that can backlash has a pool, and an item that
 * cannot does not.</i> Until now neither half held. Nothing in the mod called {@code ensurePool}, so the pool
 * and its bar were reachable only through a {@code /give} with a hand-written component — which meant
 * {@code AeIntegrity.spend}'s own javadoc ("a backlash fires only on an over-cap item, which always has one")
 * was a description of an intention rather than of the running game.
 *
 * <p><b>Both directions, and the second one matters as much as the first.</b> An item whose last dangerous
 * enchantment was extracted keeps nothing: {@code AeIntegrity.clear} exists for exactly that, and its javadoc
 * gives the reason — an inert pool would draw a bar on an ordinary item forever. So this is the one place that
 * decides whether a stack should have one, in either direction, from one reading of the item.
 *
 * <p><b>It widens and never shrinks.</b> {@code AeIntegrity.ensurePool} keeps what is in a pool when it grows
 * one, because widening is not a repair — an item that arrives damaged leaves damaged. The corollary is that
 * <b>a pool is never made smaller</b> even when the enchantment that justified its size comes off, because
 * shrinking would destroy points a player has already paid essence to refill. The only shrink is to nothing,
 * and only when nothing on the item can backlash at all.
 *
 * <p><b>Reads {@link DataComponents#ENCHANTMENTS} directly</b>, and that is the same decision
 * {@code AeBacklashRoll} made for the same reason: {@code getEnchantmentsForCrafting} routes an enchanted book
 * to {@code STORED_ENCHANTMENTS}, so going through it would give a book carrying Sharpness VII to the altar a
 * pool of its own. A book is cargo, nothing on it is in use, and nothing on it can backlash.
 *
 * <p>Server side. It writes a component, which a client may not decide.
 */
public final class AeIntegrityGrant {
    private AeIntegrityGrant() {}

    /**
     * Brings this stack's pool into line with what it carries, and reports whether anything changed.
     *
     * <p>Idempotent, which is what lets it be called from a per-tick sweep and from the roll without either
     * having to know whether the other ran. The common case by a wide margin is an item with no dangerous
     * enchantments and no pool, which costs one component read and returns.
     *
     * @return whether the stack was modified, so a caller with a reason to react can.
     */
    public static boolean ensureFor(RegistryAccess access, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        int target = PoolSize.forDepths(dangerousDepths(access, stack));
        boolean hasPool = AeIntegrity.hasPool(stack);

        if (target <= 0) {
            if (!hasPool) {
                return false;
            }
            AeIntegrity.clear(stack);
            return true;
        }

        // ensurePool is already "at least this much, keeping what is in it", so the only thing worth checking
        // first is whether it would change anything -- the sweep calls this for every stack a player carries,
        // several times a second, and a component write on every one of them would dirty every slot in their
        // inventory for no reason a player could see.
        if (hasPool && AeIntegrity.on(stack).orElseThrow().max() >= target) {
            return false;
        }
        AeIntegrity.ensurePool(stack, target);
        return true;
    }

    /**
     * The depth past cap of every enchantment on this stack that can backlash, in no particular order.
     *
     * <p>Order does not matter because {@link PoolSize#forDepths} sums, which is deliberate rather than
     * incidental: the enchantment component iterates a hash map, and a pool size that depended on that order
     * would differ between two reads of the same item.
     *
     * <p>Gated on {@link AeBacklash#canBacklash} and nothing else, so the pool and the roll agree about what
     * "dangerous" means by construction. A depth of zero in this list is a §9 enchantment that declared itself
     * dangerous at base level, and it is exactly why {@link PoolSize#BASE} is not zero.
     */
    private static int[] dangerousDepths(RegistryAccess access, ItemStack stack) {
        if (aetherial.rune.AeRunes.isRune(stack)) return new int[0];
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (enchantments.isEmpty()) {
            return new int[0];
        }

        List<Integer> depths = new ArrayList<>(enchantments.size());
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            int level = enchantments.getLevel(enchantment);
            if (AeBacklash.canBacklash(access, enchantment, level)) {
                depths.add(OverCap.depthPastCap(level, enchantment.value().getMaxLevel()));
            }
        }

        int[] flat = new int[depths.size()];
        for (int i = 0; i < flat.length; i++) {
            flat[i] = depths.get(i);
        }
        return flat;
    }
}
