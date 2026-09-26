package aetherial.enchant;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import aetherial.integrity.AeIntegrityGrant;
import aetherial.registry.AeDataComponents;
import net.minecraft.core.component.DataComponents;

/**
 * Restores item state after any successful enchantment removal.
 *
 * <p>Extraction paths used to remove the enchantment component and stop there. An Unbreaking seal then left
 * the item unbreakable forever, and a dangerous enchantment's last removal could leave an inert integrity
 * pool on an item sitting in the altar, outside the player's inventory sweep. Both are consequences of the
 * removed enchantment and have to be reconciled before the operation reports success.
 */
public final class AeRemovalCleanup {
    private AeRemovalCleanup() {}

    public static void afterRemoving(RegistryAccess access, ItemStack stack, Holder<Enchantment> removed) {
        if (removed.is(Enchantments.UNBREAKING)) {
            // The sealed-damage marker is proof the altar owns the unbreakability. An unrelated unbreakable
            // component has no marker, so unseal leaves it alone.
            AeUnbreakable.unseal(stack);
        }
        if (removed.is(AeEnchantments.PHANTOM_MANTLE)) {
            stack.remove(AeDataComponents.PHANTOM_GLIDER_WEAR);
            stack.remove(DataComponents.GLIDER);
        }
        AeIntegrityGrant.ensureFor(access, stack);
    }
}
