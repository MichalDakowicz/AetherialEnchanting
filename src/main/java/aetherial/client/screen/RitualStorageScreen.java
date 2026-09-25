package aetherial.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import aetherial.block.RitualStorageBlockEntity;
import aetherial.menu.RitualStorageMenu;

/** Four reagent categories, each with four visible physical stacks. */
public final class RitualStorageScreen extends StorageScreen<RitualStorageMenu> {
    private static final String[] CATEGORIES = {"lapis", "amethyst", "diamond", "tome"};

    public RitualStorageScreen(RitualStorageMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 202, 114);
    }

    @Override
    protected void extractStorageLabels(GuiGraphicsExtractor graphics) {
        for (int category = 0; category < CATEGORIES.length; category++) {
            graphics.text(this.font, Component.translatable(
                "gui.aetherial.ritual_storage.category." + CATEGORIES[category]), 84, 23 + category * 18, 0xFFE9DDF7);
        }
        graphics.text(this.font, Component.translatable("gui.aetherial.ritual_storage.flight_lock"),
            8, 96, 0xFFFFC45C);
    }
}
