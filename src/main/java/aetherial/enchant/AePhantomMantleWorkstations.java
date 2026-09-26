package aetherial.enchant;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.GrindstoneEvent;
import aetherial.registry.AeDataComponents;

/** Vanilla workstations may repair the wings, but cannot detach or silently discard their physical bond. */
public final class AePhantomMantleWorkstations {
    private AePhantomMantleWorkstations() {}

    public static void register(IEventBus bus) {
        bus.addListener(AePhantomMantleWorkstations::onAnvil);
        bus.addListener(AePhantomMantleWorkstations::onGrindstonePlace);
        bus.addListener(AePhantomMantleWorkstations::onGrindstoneTake);
    }

    private static void onAnvil(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        boolean leftBonded = left.has(AeDataComponents.PHANTOM_GLIDER_WEAR);
        boolean rightBonded = right.has(AeDataComponents.PHANTOM_GLIDER_WEAR);
        boolean rightMantleBook = right.is(Items.ENCHANTED_BOOK)
            && EnchantmentHelper.getEnchantmentsForCrafting(right).keySet().stream()
                .anyMatch(enchantment -> enchantment.is(AeEnchantments.PHANTOM_MANTLE));
        if (rightBonded || rightMantleBook || leftBonded && left.is(Items.ENCHANTED_BOOK)) {
            event.setCanceled(true);
            return;
        }
        if (!leftBonded) return;
        if (right.is(Items.PHANTOM_MEMBRANE) && AePhantomMantle.needsRepair(left)) {
            int perMembrane = Math.max(1, AePhantomMantle.MAX_DAMAGE / 4);
            int count = Math.min(right.getCount(), (AePhantomMantle.wear(left) + perMembrane - 1) / perMembrane);
            ItemStack output = left.copy();
            AePhantomMantle.repair(output, count * perMembrane);
            event.setOutput(output);
            event.setMaterialCost(count);
            event.setXpCost(Math.max(1, event.getXpCost()));
        } else if (!event.getOutput().isEmpty()
                && !event.getOutput().has(AeDataComponents.PHANTOM_GLIDER_WEAR)) {
            event.setCanceled(true);
        }
    }

    private static void onGrindstonePlace(GrindstoneEvent.OnPlaceItem event) {
        if (bonded(event.getTopItem()) || bonded(event.getBottomItem())) event.setCanceled(true);
    }

    private static void onGrindstoneTake(GrindstoneEvent.OnTakeItem event) {
        if (bonded(event.getTopItem()) || bonded(event.getBottomItem())) event.setCanceled(true);
    }

    private static boolean bonded(ItemStack stack) {
        return stack.has(AeDataComponents.PHANTOM_GLIDER_WEAR);
    }
}
