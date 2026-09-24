package aetherial.client;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import aetherial.client.screen.GuideScreen;
import aetherial.registry.AeItems;

/** Opens the portable guide without naming a client screen from common item code. */
public final class GuidebookInput {
    private GuidebookInput() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(GuidebookInput::onRightClickItem);
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide() && event.getItemStack().is(AeItems.GUIDEBOOK.get())) {
            Minecraft.getInstance().setScreenAndShow(new GuideScreen());
        }
    }
}
