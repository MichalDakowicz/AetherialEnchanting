package aetherial.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import aetherial.client.screen.EnchantmentLookupScreen;

/**
 * The lookup shortcut, in the world and over a container.
 *
 * <p>Over a container it opens as a screen layer, which is what keeps that inventory's menu alive while its
 * item is being looked up. From the world there is no menu to keep, so it opens as an ordinary screen — see
 * {@link #tick} for why the layer is wrong there.
 */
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

    /**
     * From the world the lookup is opened with {@code setScreen}, not as a layer.
     *
     * <p>{@code Gui.pushScreenLayer} does not release the mouse and does not call {@code KeyMapping.releaseAll},
     * where {@code setScreen} does both. Pushed from an empty screen that leaves the game in a half state that
     * is neither: the cursor stays captured so no widget can be clicked, while {@code handlesGameInput} is
     * already false so walking is dead too — all that survives is the camera turning under a panel the
     * reader cannot reach. A layer is the right tool only where there is a screen underneath worth preserving,
     * which is the container path below; with nothing underneath it buys nothing and costs the cursor.
     *
     * <p>The stack is provably empty here, because {@code screen()} is null: a layer can only be pushed under a
     * non-null screen and is only ever popped back into one. So {@code setScreen}'s own {@code clearScreenLayers}
     * discards nothing, and {@code onClose} lands back on {@code setScreen(null)}, which re-grabs the mouse.
     */
    private static void tick(ClientTickEvent.Post event) {
        while (LOOKUP.consumeClick()) {
            Minecraft client = Minecraft.getInstance();
            if (client.gui.screen() == null && client.level != null && client.player != null) {
                client.gui.setScreen(new EnchantmentLookupScreen(ItemStack.EMPTY));
            }
        }
    }

    private static void keyPressed(ScreenEvent.KeyPressed.Post event) {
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
        // Post runs only when the screen did not claim the key. The recursive focus check also catches search
        // boxes that are screen children without being Screen#getFocused(), which is how several inventory
        // and overlay search bars are assembled. Together they keep a printable K available for text entry.
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> container)
                || hasFocusedTextField(event.getScreen())) {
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

    private static boolean hasFocusedTextField(GuiEventListener listener) {
        if (listener instanceof EditBox box && box.isFocused()) {
            return true;
        }
        if (listener instanceof ContainerEventHandler container) {
            for (GuiEventListener child : container.children()) {
                if (hasFocusedTextField(child)) {
                    return true;
                }
            }
        }
        return false;
    }
}
