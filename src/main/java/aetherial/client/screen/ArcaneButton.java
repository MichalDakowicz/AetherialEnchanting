package aetherial.client.screen;

import java.util.function.BooleanSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** A keyboard-narrated button whose frame belongs to the altar rather than the vanilla stone GUI. */
public class ArcaneButton extends Button {
    private final BooleanSupplier selected;

    public ArcaneButton(int x, int y, int width, int height, Component message, OnPress onPress,
                        BooleanSupplier selected) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.selected = selected;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        boolean lit = this.active && (this.isHoveredOrFocused() || this.selected.getAsBoolean());
        int left = this.getX();
        int top = this.getY();
        int right = left + this.getWidth();
        int bottom = top + this.getHeight();

        graphics.fillGradient(left, top, right, bottom,
            lit ? 0xFF70489C : 0xFF30253E,
            lit ? 0xFF3B2A5C : 0xFF1C182D);
        int edge = lit ? 0xFFD1A7FF : this.active ? 0xFF775C8E : 0xFF4B4258;
        graphics.horizontalLine(left, right - 1, top, edge);
        graphics.verticalLine(left, top, bottom - 1, edge);
        graphics.horizontalLine(left, right - 1, bottom - 1, lit ? 0xFF7D5AB0 : 0xFF493A5C);
        graphics.verticalLine(right - 1, top, bottom - 1, lit ? 0xFF7D5AB0 : 0xFF493A5C);
        if (lit) {
            graphics.fill(left + 3, top + 2, left + 4, bottom - 2, 0xFFC596FF);
        }

        var font = Minecraft.getInstance().font;
        int text = this.active ? 0xFFE9DDF9 : 0xFF998DA8;
        int x = left + (this.getWidth() - font.width(this.getMessage())) / 2;
        int y = top + (this.getHeight() - 8) / 2;
        graphics.text(font, this.getMessage(), x, y, text);
    }
}
