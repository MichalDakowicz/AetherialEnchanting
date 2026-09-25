package aetherial.client.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import aetherial.menu.BookStorageMenu;

/** Four ordinary-book slots in the mod's stone-and-violet container frame. */
public final class BookStorageScreen extends StorageScreen<BookStorageMenu> {
    public BookStorageScreen(BookStorageMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166, 72);
    }
}
