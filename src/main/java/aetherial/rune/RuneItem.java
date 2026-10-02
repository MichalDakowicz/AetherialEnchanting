package aetherial.rune;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** The carrier's ordinary enchantment component gives vanilla tooltips and glint without acting as a book. */
public final class RuneItem extends Item {
    public RuneItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable(AeRunes.isBlank(stack)
            ? "tooltip.aetherial.rune.blank" : "tooltip.aetherial.rune.prepared"));
    }
}
