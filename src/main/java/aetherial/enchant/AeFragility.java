package aetherial.enchant;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import aetherial.registry.AeDataComponents;

/** Durability repair is forbidden; the separate integrity pool remains untouched. */
public final class AeFragility {
    private AeFragility() {}

    public static boolean has(ItemStack stack) {
        return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet().stream()
            .anyMatch(entry -> entry.getIntValue() > 0 && entry.getKey().is(AeEnchantments.FRAGILITY));
    }

    public static void register(IEventBus bus) {
        bus.addListener(AeFragility::onAnvil);
    }

    private static void onAnvil(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        // The setter guard would otherwise leave a paid, unchanged result. Refuse repair inputs entirely,
        // while still allowing names and enchanted books. Either input can introduce the curse.
        if ((has(left) || has(right)) && !right.isEmpty() && !right.is(Items.ENCHANTED_BOOK)
                && (left.isValidRepairItem(right) || left.is(right.getItem())
                    || left.has(AeDataComponents.PHANTOM_GLIDER_WEAR) && right.is(Items.PHANTOM_MEMBRANE))) {
            event.setCanceled(true);
        }
    }
}
