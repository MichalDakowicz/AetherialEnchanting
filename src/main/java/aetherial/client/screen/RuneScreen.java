package aetherial.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import aetherial.extract.AePurse;
import aetherial.menu.RuneLayout;
import aetherial.menu.RuneMenu;
import aetherial.rune.AeRuneApplication;
import aetherial.rune.AeRunes;

/** Two visible inputs and one explicit commit; a refusal never removes a physical carrier. */
public final class RuneScreen extends net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<RuneMenu> {
    private final Player player;
    private ArcaneButton apply;

    public RuneScreen(RuneMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, RuneLayout.WIDTH, RuneLayout.HEIGHT);
        this.player = inventory.player;
        this.inventoryLabelY = RuneLayout.INVENTORY_LABEL_Y;
    }

    @Override protected void init() {
        super.init();
        this.apply = this.addRenderableWidget(new ArcaneButton(this.leftPos + RuneLayout.APPLY_X,
            this.topPos + RuneLayout.APPLY_Y, RuneLayout.APPLY_WIDTH, RuneLayout.APPLY_HEIGHT,
            Component.translatable("gui.aetherial.rune.apply"), button -> {
                if (this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
            }, () -> false));
        this.updateApplyButton();
    }

    private ItemStack prepared() {
        ItemStack legacy = AeRunes.convertLegacy(this.menu.rune());
        return legacy.isEmpty() ? this.menu.rune() : legacy;
    }

    @Override protected void containerTick() {
        super.containerTick();
        this.updateApplyButton();
    }

    private void updateApplyButton() {
        this.apply.active = AeRuneApplication.check(this.player.registryAccess(), this.menu.target(), this.prepared(),
            AePurse.reading(this.player)) == AeRuneApplication.Verdict.ALLOWED;
    }

    @Override public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partialTick) {
        super.extractBackground(graphics, x, y, partialTick);
        graphics.fill(this.leftPos, this.topPos, this.leftPos + RuneLayout.WIDTH,
            this.topPos + RuneLayout.HEIGHT, 0xFF171326);
        // Unlike fill's opposite corner, outline takes a width and height. Passing absolute coordinates
        // grew the frame across the whole screen; slot borders also keep adjacent wells visibly separate.
        graphics.outline(this.leftPos, this.topPos, RuneLayout.WIDTH, RuneLayout.HEIGHT, 0xFF9B78B9);
        for (var slot : this.menu.slots) {
            int left = this.leftPos + slot.x - 1;
            int top = this.topPos + slot.y - 1;
            graphics.fill(left, top, left + 18, top + 18, 0xFF100D20);
            graphics.horizontalLine(left, left + 17, top, 0xFF382A50);
            graphics.verticalLine(left, top, top + 17, 0xFF382A50);
            graphics.horizontalLine(left, left + 17, top + 17, 0xFF9B78B9);
            graphics.verticalLine(left + 17, top, top + 17, 0xFF9B78B9);
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.text(this.font, this.title, 8, 6, 0xFFE9DDF7);
        graphics.centeredText(this.font, Component.translatable("gui.aetherial.rune.item"),
            RuneLayout.ITEM_X + 8, 20, 0xFFE9DDF7);
        graphics.centeredText(this.font, Component.translatable("gui.aetherial.rune.carrier"),
            RuneLayout.RUNE_X + 8, 20, 0xFFE9DDF7);
        ItemStack rune = this.prepared();
        var price = AeRuneApplication.price(rune);
        if (AeRunes.isPrepared(rune)) {
            graphics.centeredText(this.font, Component.translatable("gui.aetherial.rune.price",
                price.essence(), price.experience()), RuneLayout.WIDTH / 2, RuneLayout.PRICE_Y, 0xFFE9DDF7);
        }
        var verdict = AeRuneApplication.check(this.player.registryAccess(), this.menu.target(), rune,
            AePurse.reading(this.player));
        Component status = Component.translatable("message.aetherial.rune."
            + verdict.name().toLowerCase(java.util.Locale.ROOT));
        var lines = this.font.split(status, RuneLayout.WIDTH - 16);
        for (int line = 0; line < Math.min(lines.size(), RuneLayout.STATUS_LINES); line++) {
            graphics.centeredText(this.font, lines.get(line), RuneLayout.WIDTH / 2,
                RuneLayout.STATUS_Y + line * 9, 0xFF988BA9);
        }
        graphics.text(this.font, Component.translatable("container.inventory"), 8, this.inventoryLabelY, 0xFFE9DDF7);
    }
}
