package aetherial.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import aetherial.extract.AePurse;
import aetherial.menu.RuneMenu;
import aetherial.rune.AeRuneApplication;
import aetherial.rune.AeRunes;

/** Two visible inputs and one explicit commit; a refusal never removes a physical carrier. */
public final class RuneScreen extends net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<RuneMenu> {
    private final Player player;
    private ArcaneButton apply;

    public RuneScreen(RuneMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 198);
        this.player = inventory.player;
        this.inventoryLabelY = 104;
    }

    @Override protected void init() {
        super.init();
        this.apply = this.addRenderableWidget(new ArcaneButton(this.leftPos + 36, this.topPos + 79, 104, 18,
            Component.translatable("gui.aetherial.rune.apply"), button -> {
                if (this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
            }, () -> false));
    }

    private ItemStack prepared() {
        ItemStack legacy = AeRunes.convertLegacy(this.menu.rune());
        return legacy.isEmpty() ? this.menu.rune() : legacy;
    }

    @Override protected void containerTick() {
        super.containerTick();
        this.apply.active = AeRuneApplication.check(this.player.registryAccess(), this.menu.target(), this.prepared(),
            AePurse.reading(this.player)) == AeRuneApplication.Verdict.ALLOWED;
    }

    @Override public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partialTick) {
        super.extractBackground(graphics, x, y, partialTick);
        graphics.fill(this.leftPos, this.topPos, this.leftPos + 176, this.topPos + 198, 0xFF171326);
        graphics.outline(this.leftPos, this.topPos, this.leftPos + 176, this.topPos + 198, 0xFF9B78B9);
        for (var slot : this.menu.slots) {
            graphics.fill(this.leftPos + slot.x - 1, this.topPos + slot.y - 1,
                this.leftPos + slot.x + 17, this.topPos + slot.y + 17, 0xFF100D20);
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.text(this.font, this.title, 8, 6, 0xFFE9DDF7);
        graphics.text(this.font, Component.translatable("gui.aetherial.rune.item"), 36, 20, 0xFFE9DDF7);
        graphics.text(this.font, Component.translatable("gui.aetherial.rune.carrier"), 108, 20, 0xFFE9DDF7);
        var price = AeRuneApplication.price(this.prepared());
        if (AeRunes.isPrepared(this.prepared())) {
            graphics.centeredText(this.font, Component.translatable("gui.aetherial.rune.price",
                price.essence(), price.experience()), 88, 54, 0xFFE9DDF7);
        }
        var verdict = AeRuneApplication.check(this.player.registryAccess(), this.menu.target(), this.prepared(),
            AePurse.reading(this.player));
        graphics.centeredText(this.font, Component.translatable("message.aetherial.rune."
            + verdict.name().toLowerCase(java.util.Locale.ROOT)), 88, 66, 0xFF988BA9);
        graphics.text(this.font, Component.translatable("container.inventory"), 8, this.inventoryLabelY, 0xFFE9DDF7);
    }
}
