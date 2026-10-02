package aetherial.rune;

import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import aetherial.artifact.AeArtifactGates;
import aetherial.enchant.AeEnchantmentProfile;

/** Anvil repairs remain ordinary; new artifact-gated levels and rune application have their own workstations. */
public final class AeCarrierWorkstations {
    private AeCarrierWorkstations() {}

    public static void register(IEventBus bus) { bus.addListener(AeCarrierWorkstations::onAnvil); }

    private static void onAnvil(AnvilUpdateEvent event) {
        if (AeRunes.isRune(event.getLeft()) || AeRunes.isRune(event.getRight())
                || AeRuneBooks.hasRunePower(event.getLeft()) || AeRuneBooks.hasRunePower(event.getRight())) {
            event.setCanceled(true);
            return;
        }
        ItemEnchantments left = EnchantmentHelper.getEnchantmentsForCrafting(event.getLeft());
        ItemEnchantments right = EnchantmentHelper.getEnchantmentsForCrafting(event.getRight());
        for (var power : right.keySet()) {
            int oldLevel = left.getLevel(power);
            int sourceLevel = right.getLevel(power);
            int newLevel = oldLevel == sourceLevel ? oldLevel + 1 : Math.max(oldLevel, sourceLevel);
            newLevel = Math.min(newLevel, power.value().getMaxLevel());
            if (AeEnchantmentProfile.isRune(power) && newLevel > oldLevel) {
                event.setCanceled(true);
                return;
            }
            var id = power.unwrapKey().orElseThrow().identifier();
            if (!id.getNamespace().equals("aetherial")) continue;
            // Two lower-level copies are not paid carriers of the gated upper level. Refusing this merge
            // sends that creation to the altar instead of silently charging an invisible third anvil input.
            if (AeArtifactGates.requirement(id.getPath(), Math.max(oldLevel, sourceLevel), newLevel) != null) {
                event.setCanceled(true);
                return;
            }
        }
    }
}
