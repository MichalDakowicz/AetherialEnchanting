package aetherial.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.gui.GuiLayer;

import aetherial.AeColours;
import aetherial.essence.AeEssence;
import aetherial.essence.EssenceLevels;

/**
 * The essence tank: a vertical bar in the bottom-right corner, always on screen.
 *
 * <p>Essence is a second experience bar (settled 2026-09-21), and this is where a player reads it. <b>Vertical
 * and in the corner rather than horizontal beside the experience bar</b>, at the user's asking, and the shape
 * earns itself: a tank filling upwards is a different gesture from a bar filling sideways, so the two resources
 * are never mistaken for one another at a glance, and the corner is the only part of the HUD vanilla leaves
 * genuinely empty in survival.
 *
 * <p><b>Always drawn, even at nothing.</b> An empty tank is information — it is how a player learns the resource
 * exists at all, and this mod has no other always-visible surface. Hiding it until the first mote was collected
 * would mean the one moment it would explain itself is the one moment it is absent.
 *
 * <p>Nothing here decides anything. The level and the fill both come from {@link EssenceLevels}, which is
 * game-free and unit-tested, so the HUD and the altar panel cannot disagree about what a bank is worth.
 */
public class EssenceHud implements GuiLayer {
    /** Inside of the tank, in pixels. Tall and narrow so it reads as a gauge rather than as a second hotbar. */
    private static final int INNER_WIDTH = 6;
    private static final int INNER_HEIGHT = 48;

    /** Clear of the screen edge by the same margin vanilla keeps around the hotbar. */
    private static final int MARGIN = 10;

    /** The dark surround. Vanilla's own HUD outline value, so the tank sits in the same visual family. */
    private static final int BORDER = 0xFF000000;

    /** What an empty tank shows through. Dark enough to read as "space to fill" rather than as a filled bar. */
    private static final int EMPTY = 0xB0202020;

    @Override
    public void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;

        // A spectator has no bank worth showing and no way to fill one, which is the same reason vanilla hides
        // the experience bar for them.
        if (player == null || player.isSpectator()) {
            return;
        }

        int balance = AeEssence.balance(player);
        int level = EssenceLevels.levelFor(balance);
        float progress = EssenceLevels.progress(balance);

        int right = graphics.guiWidth() - MARGIN;
        int bottom = graphics.guiHeight() - MARGIN;
        int left = right - INNER_WIDTH;
        int top = bottom - INNER_HEIGHT;

        // Border drawn as one rectangle a pixel larger on every side, then the inside over it. Cheaper than
        // four lines and it cannot leave a gap at a corner.
        graphics.fill(left - 1, top - 1, right + 1, bottom + 1, BORDER);
        graphics.fill(left, top, right, bottom, EMPTY);

        // Filled from the bottom, because a tank fills upwards. Rounded rather than truncated, and floored at
        // one pixel for any non-zero progress: a player who has just started a level should see that they have,
        // where a truncating bar would show nothing for the first fiftieth of every level.
        int filled = progress <= 0.0F ? 0 : Math.max(1, Math.round(progress * INNER_HEIGHT));
        if (filled > 0) {
            graphics.fill(left, bottom - filled, right, bottom, 0xFF000000 | AeColours.AETHERIAL);
        }

        // The level above the tank, centred on it. Above rather than below because below is where the hotbar's
        // own text sits, and two numbers on one line would be read as one.
        String label = String.valueOf(level);
        int labelX = left + INNER_WIDTH / 2 - minecraft.font.width(label) / 2;
        graphics.text(minecraft.font, label, labelX, top - 10, 0xFF000000 | AeColours.AETHERIAL);
    }
}
