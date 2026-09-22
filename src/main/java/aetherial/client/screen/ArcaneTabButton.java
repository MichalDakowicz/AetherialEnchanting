package aetherial.client.screen;

import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A mode rune on the narrow rail outside the altar's stone panel. */
public class ArcaneTabButton extends Button {
    private final Identifier icon;
    private final BooleanSupplier selected;
    private final BooleanSupplier tooltipSuppressed;

    public ArcaneTabButton(int x, int y, Component message, Identifier icon, OnPress onPress,
                           BooleanSupplier selected, BooleanSupplier tooltipSuppressed) {
        super(x, y, 27, 28, message, onPress, DEFAULT_NARRATION);
        this.icon = icon;
        this.selected = selected;
        this.tooltipSuppressed = tooltipSuppressed;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = this.getX();
        int y = this.getY();
        boolean lit = this.selected.getAsBoolean() || this.isHoveredOrFocused();
        graphics.fillGradient(x, y, x + 27, y + 28,
            lit ? 0xFF644284 : 0xFF2B233E, lit ? 0xFF332448 : 0xFF151326);
        int edge = lit ? 0xFFD5A2F8 : 0xFF826995;
        graphics.horizontalLine(x, x + 26, y, edge);
        graphics.verticalLine(x + 26, y, y + 27, edge);
        graphics.horizontalLine(x, x + 26, y + 27, 0xFF634774);
        graphics.verticalLine(x, y, y + 27, 0xFF634774);
        if (this.selected.getAsBoolean()) graphics.fill(x, y + 4, x + 2, y + 24, 0xFFFFD494);
        graphics.blit(RenderPipelines.GUI_TEXTURED, this.icon, x + 5, y + 6, 0, 0, 16, 16, 16, 16);
        if (this.isHoveredOrFocused() && !this.tooltipSuppressed.getAsBoolean()) {
            graphics.setTooltipForNextFrame(this.getMessage(), mouseX, mouseY);
        }
    }
}
