package aetherial.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import aetherial.AetherialEnchanting;
import aetherial.menu.ShelfMenu;

/** A quiet, local view of the shelf's sixteen physical book slots. */
public final class ShelfScreen extends AbstractContainerScreen<ShelfMenu> {
    private static final int PANEL_FILL = 0xFF171326;
    private static final int PANEL_LIGHT = 0xFF9B78B9;
    private static final int PANEL_DARK = 0xFF382A50;
    private static final int WELL_FILL = 0xFF100D20;
    private static final int TEXT = 0xFFE9DDF7;
    private static final int HELP = 0xFFB8A8CC;

    public ShelfScreen(ShelfMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 184);
        this.inventoryLabelY = 96;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int left = this.leftPos;
        int top = this.topPos;
        graphics.fill(left, top, left + this.getImageWidth(), top + this.getImageHeight(), PANEL_FILL);
        graphics.horizontalLine(left, left + this.getImageWidth() - 1, top, PANEL_LIGHT);
        graphics.verticalLine(left, top, top + this.getImageHeight() - 1, PANEL_LIGHT);
        graphics.horizontalLine(left, left + this.getImageWidth() - 1, top + this.getImageHeight() - 1,
            PANEL_DARK);
        graphics.verticalLine(left + this.getImageWidth() - 1, top, top + this.getImageHeight() - 1,
            PANEL_DARK);

        for (Slot slot : this.menu.slots) {
            graphics.fill(left + slot.x - 1, top + slot.y - 1, left + slot.x + 17, top + slot.y + 17,
                WELL_FILL);
            graphics.horizontalLine(left + slot.x - 1, left + slot.x + 16, top + slot.y - 1, PANEL_DARK);
            graphics.verticalLine(left + slot.x - 1, top + slot.y - 1, top + slot.y + 16, PANEL_DARK);
            graphics.horizontalLine(left + slot.x - 1, left + slot.x + 16, top + slot.y + 16, PANEL_LIGHT);
            graphics.verticalLine(left + slot.x + 16, top + slot.y - 1, top + slot.y + 16, PANEL_LIGHT);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, 8, 6, TEXT);
        graphics.text(this.font, Component.translatable("gui.aetherial.shelf.shift_click"), 8, 61, HELP);
        graphics.text(this.font, Component.translatable("gui.aetherial.shelf.split_cost"), 8, 72, HELP);
        graphics.text(this.font, Component.translatable("container.inventory"), 8, this.inventoryLabelY, TEXT);
    }
}
