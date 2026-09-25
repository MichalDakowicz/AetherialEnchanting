package aetherial.client.screen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import aetherial.menu.StorageMenu;

/** Shared stone-and-violet frame for the two directly inspectable physical stores. */
public abstract class StorageScreen<T extends AbstractContainerMenu & StorageMenu>
        extends AbstractContainerScreen<T> {
    private static final int PANEL_FILL = 0xFF171326;
    private static final int PANEL_LIGHT = 0xFF9B78B9;
    private static final int PANEL_DARK = 0xFF382A50;
    private static final int WELL_FILL = 0xFF100D20;
    private static final int TEXT = 0xFFE9DDF7;
    private static final int RESERVED = 0xFFFFC45C;

    protected StorageScreen(T menu, Inventory inventory, Component title, int width, int height,
                            int inventoryLabelY) {
        super(menu, inventory, title, width, height);
        this.inventoryLabelY = inventoryLabelY;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int left = this.leftPos;
        int top = this.topPos;
        int right = left + this.getImageWidth();
        int bottom = top + this.getImageHeight();
        graphics.fill(left, top, right, bottom, PANEL_FILL);
        graphics.horizontalLine(left, right - 1, top, PANEL_LIGHT);
        graphics.verticalLine(left, top, bottom - 1, PANEL_LIGHT);
        graphics.horizontalLine(left, right - 1, bottom - 1, PANEL_DARK);
        graphics.verticalLine(right - 1, top, bottom - 1, PANEL_DARK);

        for (int index = 0; index < this.menu.slots.size(); index++) {
            Slot slot = this.menu.slots.get(index);
            if (!slot.isActive()) continue;
            int x = left + slot.x - 1;
            int y = top + slot.y - 1;
            int reserved = index < this.menu.storageSlotCount() ? this.menu.reservedAmount(index) : 0;
            graphics.fill(x, y, x + 18, y + 18, WELL_FILL);
            graphics.horizontalLine(x, x + 17, y, PANEL_DARK);
            graphics.verticalLine(x, y, y + 17, PANEL_DARK);
            graphics.horizontalLine(x, x + 17, y + 17, reserved > 0 ? RESERVED : PANEL_LIGHT);
            graphics.verticalLine(x + 17, y, y + 17, reserved > 0 ? RESERVED : PANEL_LIGHT);
            if (reserved > 0) graphics.outline(x + 1, y + 1, x + 17, y + 17, RESERVED);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, 8, 6, TEXT);
        graphics.text(this.font, Component.translatable("container.inventory"), 8, this.inventoryLabelY, TEXT);
        this.extractStorageLabels(graphics);
    }

    protected void extractStorageLabels(GuiGraphicsExtractor graphics) {}

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        Slot hovered = this.getHoveredSlot();
        if (hovered == null || !hovered.hasItem()) return;

        int storageSlot = -1;
        for (int index = 0; index < this.menu.storageSlotCount(); index++) {
            if (this.menu.slots.get(index) == hovered) {
                storageSlot = index;
                break;
            }
        }
        if (storageSlot < 0) return;
        int reserved = this.menu.reservedAmount(storageSlot);
        if (reserved == 0) return;

        List<Component> tooltip = new ArrayList<>(this.getTooltipFromContainerItem(hovered.getItem()));
        tooltip.add(Component.translatable("gui.aetherial.storage.reserved", reserved).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("gui.aetherial.storage.available",
            this.menu.availableAmount(storageSlot)));
        graphics.setComponentTooltipForNextFrame(this.font, tooltip, mouseX, mouseY);
    }
}
