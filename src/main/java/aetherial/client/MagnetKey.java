package aetherial.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import aetherial.network.MagnetTogglePayload;

/** Rebindable world shortcut; typing in screens cannot toggle an equipped enchantment. */
public final class MagnetKey {
    private static final KeyMapping TOGGLE = new KeyMapping("key.aetherial.magnet", GLFW.GLFW_KEY_M,
        KeyMapping.Category.GAMEPLAY);

    private MagnetKey() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(TOGGLE));
        NeoForge.EVENT_BUS.addListener(MagnetKey::tick);
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        while (TOGGLE.consumeClick()) {
            if (client.gui.screen() == null && client.level != null && client.player != null) {
                ClientPacketDistributor.sendToServer(MagnetTogglePayload.INSTANCE);
            }
        }
    }
}
