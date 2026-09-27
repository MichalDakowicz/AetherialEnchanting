package aetherial.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.gui.GuiLayer;

import aetherial.AeColours;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.PullbackPower;

public final class PullbackHud implements GuiLayer {
    private static final int BAR_WIDTH = 26;
    private static final int BAR_HEIGHT = 3;
    private static final int EMPTY = 0xB0202020;
    private static final int READY = 0xFFFFFFFF;
    private static final Component READY_LABEL = Component.translatable("hud.aetherial.pullback_ready");

    @Override
    public void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || player.isSpectator() || minecraft.gui.hud.isHidden()
            || minecraft.gui.screen() != null || !player.isUsingItem()) {
            return;
        }

        ItemStack bow = player.getUseItem();
        if (!(bow.getItem() instanceof BowItem)) {
            return;
        }

        int level = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.PULLBACK).map(bow.getEnchantments()::getLevel).orElse(0);
        if (level <= 0) {
            return;
        }

        float heldTicks = player.getTicksUsingItem(deltaTracker.getGameTimeDeltaTicks());
        if (heldTicks < PullbackPower.FULL_DRAW_TICKS) {
            return;
        }

        float progress = PullbackPower.overdrawProgress(heldTicks);
        boolean ready = progress >= 1.0F;
        int left = (graphics.guiWidth() - BAR_WIDTH) / 2;
        int top = graphics.guiHeight() / 2 + 23;

        // Keep the cue below vanilla's crosshair attack indicator, which occupies the space immediately
        // under the crosshair. The label gives a second, non-colour signal at full overdraw.
        graphics.fill(left - 1, top - 1, left + BAR_WIDTH + 1, top + BAR_HEIGHT + 1, 0xFF000000);
        graphics.fill(left, top, left + BAR_WIDTH, top + BAR_HEIGHT, EMPTY);
        int filled = Math.round(progress * BAR_WIDTH);
        if (filled > 0) {
            graphics.fill(left, top, left + filled, top + BAR_HEIGHT,
                ready ? READY : AeColours.opaque(AeColours.AETHERIAL));
        }

        if (ready) {
            int labelX = graphics.guiWidth() / 2 - minecraft.font.width(READY_LABEL) / 2;
            graphics.text(minecraft.font, READY_LABEL, labelX + 1, top + 6, 0xFF000000);
            graphics.text(minecraft.font, READY_LABEL, labelX, top + 5,
                AeColours.opaque(AeColours.AETHERIAL));
        }
    }
}
