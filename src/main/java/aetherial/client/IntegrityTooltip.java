package aetherial.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import aetherial.integrity.AeIntegrity;
import aetherial.integrity.Integrity;

/**
 * Puts the exact integrity figure on the tooltip, beneath whatever else the item has to say.
 *
 * <p>The bar in the slot carries the glance; this carries the number, because "how many more backlashes before
 * this item is in trouble" is a question a bar thirteen pixels wide cannot answer.
 *
 * <p>Always shown rather than gated behind the advanced tooltip, unlike vanilla's durability figure. Durability
 * has a bar a player already understands and a failure mode they have seen; integrity has neither, and a number
 * nobody can find is the same as no number.
 */
public final class IntegrityTooltip {
    private IntegrityTooltip() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(IntegrityTooltip::onItemTooltip);
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        Integrity integrity = AeIntegrity.on(event.getItemStack()).orElse(null);
        if (integrity == null) {
            return;
        }

        int colour = integrity.isDepleted() ? AeIntegrityDisplay.DEPLETED_COLOUR : AeIntegrityDisplay.BAR_COLOUR;

        event.getToolTip().add(Component.translatable("tooltip.aetherial.integrity",
                integrity.current(), integrity.max())
            .setStyle(Style.EMPTY.withColor(TextColor.fromRgb(colour))));

        // A second line at zero, and only at zero. Colouring the figure red was the first attempt on its own
        // and it is not enough: "Integrity 0 / 40" states a number, and a player who has never run one dry has
        // no way to know what the number costs them. The line says the consequence instead, because that is
        // the part they can act on -- and it deliberately does not put a figure on the chance, which is the
        // open half of still-open 23.
        if (integrity.isDepleted()) {
            event.getToolTip().add(Component.translatable("tooltip.aetherial.integrity.depleted")
                .setStyle(Style.EMPTY.withColor(TextColor.fromRgb(AeIntegrityDisplay.DEPLETED_COLOUR))));
        }
    }
}
