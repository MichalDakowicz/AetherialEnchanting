package aetherial.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;

import aetherial.AetherialEnchanting;
import aetherial.registry.AeItems;

/** Loaded only by JEI's plugin scan, keeping the recipe viewer optional. */
@JeiPlugin
public final class AeJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return AetherialEnchanting.id("jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        // All Rune powers share one item. Without component identity JEI collapses the creative variants
        // into one entry; enchantment equality distinguishes powers and levels without splitting by wear/name.
        registration.registerFromDataComponentTypes(AeItems.RUNE.get(), DataComponents.ENCHANTMENTS);
    }
}
