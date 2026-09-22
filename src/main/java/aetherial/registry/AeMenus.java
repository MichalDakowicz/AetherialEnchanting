package aetherial.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import aetherial.AetherialEnchanting;
import aetherial.menu.AltarMenu;

/**
 * Menu types. One, so far — the altar's.
 *
 * <p>Registered through {@link IMenuTypeExtension#create} rather than plain {@code MenuType::new} because the
 * altar's screen has to arrive knowing something: the room survey, and the position it was opened at. That is
 * what the extra-data buffer is for, and it is the reason this mod needs no networking subsystem to show a
 * structure panel — see {@code AltarMenu} for the limitation that buys.
 */
public final class AeMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, AetherialEnchanting.MOD_ID);

    /** Section 2's structure panel. Section 3's ritual surface will grow from the same type. */
    public static final DeferredHolder<MenuType<?>, MenuType<AltarMenu>> ALTAR =
            MENUS.register("aetherial_altar", () -> IMenuTypeExtension.create(AltarMenu::new));

    private AeMenus() {}
}
