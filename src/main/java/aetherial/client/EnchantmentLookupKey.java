package aetherial.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import aetherial.client.screen.EnchantmentLookupScreen;

/** A screen layer keeps the inventory's menu alive while its item is being looked up. */
public final class EnchantmentLookupKey {
    private static final KeyMapping LOOKUP = new KeyMapping("key.aetherial.lookup", GLFW.GLFW_KEY_K,
        KeyMapping.Category.INVENTORY);

    private EnchantmentLookupKey() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(LOOKUP));
        NeoForge.EVENT_BUS.addListener(EnchantmentLookupKey::tick);
        NeoForge.EVENT_BUS.addListener(EnchantmentLookupKey::keyPressed);
        NeoForge.EVENT_BUS.addListener(EnchantmentLookupKey::mousePressed);
    }

    private static void tick(ClientTickEvent.Post event) {
        while (LOOKUP.consumeClick()) {
            Minecraft client = Minecraft.getInstance();
            if (client.gui.screen() == null && client.level != null && client.player != null) {
                client.gui.pushScreenLayer(new EnchantmentLookupScreen(ItemStack.EMPTY));
            }
        }
    }

    private static void keyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (LOOKUP.isActiveAndMatches(InputConstants.getKey(event.getKeyEvent())) && open(event)) {
            event.setCanceled(true);
        }
    }

    private static void mousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (LOOKUP.isActiveAndMatches(InputConstants.Type.MOUSE.getOrCreate(event.getMouseButtonEvent().button()))
                && open(event)) {
            event.setCanceled(true);
        }
    }

    private static boolean open(ScreenEvent event) {
        // Restrict interception to inventories: typing K in chat, a search field or Controls must remain typing.
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> container)
                || container.getFocused() instanceof EditBox) {
            return false;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) {
            return false;
        }
        var slot = container.getHoveredSlot();
        ItemStack hovered = slot != null && slot.hasItem() ? slot.getItem().copy() : ItemStack.EMPTY;
        client.gui.pushScreenLayer(new EnchantmentLookupScreen(hovered));
        return true;
    }
}
