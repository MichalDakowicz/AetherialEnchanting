package aetherial.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import aetherial.AetherialEnchanting;
import aetherial.menu.AltarMenu;
import aetherial.menu.BookStorageMenu;
import aetherial.menu.RitualStorageMenu;
import aetherial.menu.ShelfMenu;

/**
 * Menu types for the altar and its local storage inventories.
 *
 * <p>Registered through {@link IMenuTypeExtension#create} rather than plain {@code MenuType::new} because the
 * altar's screen has to arrive knowing something: the room survey, and the position it was opened at. That is
 * what the extra-data buffer is for, and it is the reason this mod needs no networking subsystem to show a
 * structure panel — see {@code AltarMenu} for the limitation that buys.
 */
public final class AeMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, AetherialEnchanting.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<aetherial.menu.RuneMenu>> RUNE_INSCRIBER =
        MENUS.register("rune_inscriber", () -> IMenuTypeExtension.create(aetherial.menu.RuneMenu::new));

    /** Section 2's structure panel. */
    public static final DeferredHolder<MenuType<?>, MenuType<AltarMenu>> ALTAR =
            MENUS.register("aetherial_altar", () -> IMenuTypeExtension.create(AltarMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<BookStorageMenu>> BOOK_STORAGE =
            MENUS.register("book_storage", () -> IMenuTypeExtension.create(BookStorageMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<RitualStorageMenu>> RITUAL_STORAGE =
            MENUS.register("ritual_storage", () -> IMenuTypeExtension.create(RitualStorageMenu::new));

    /** One shelf's sixteen physical book slots, opened only through a connected altar. */
    public static final DeferredHolder<MenuType<?>, MenuType<ShelfMenu>> SHELF =
            MENUS.register("aetherial_shelf", () -> IMenuTypeExtension.create(ShelfMenu::new));

    private AeMenus() {}
}
