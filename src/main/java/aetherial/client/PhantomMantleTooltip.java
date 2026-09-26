package aetherial.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import aetherial.enchant.AePhantomMantle;
import aetherial.registry.AeDataComponents;

/** Makes the separate glider pool visible on the chestplate and its transport book. */
public final class PhantomMantleTooltip {
    private PhantomMantleTooltip() {}

    public static void register(IEventBus bus) {
        bus.addListener(PhantomMantleTooltip::onTooltip);
    }

    private static void onTooltip(ItemTooltipEvent event) {
        if (!event.getItemStack().has(AeDataComponents.PHANTOM_GLIDER_WEAR)) return;
        int maximum = AePhantomMantle.MAX_DAMAGE - 1;
        int remaining = maximum - AePhantomMantle.wear(event.getItemStack());
        event.getToolTip().add(Component.translatable("tooltip.aetherial.phantom_mantle", remaining, maximum)
            .setStyle(Style.EMPTY.withColor(TextColor.fromRgb(remaining == 0 ? 0xCC6666 : 0xB982E8))));
    }
}
