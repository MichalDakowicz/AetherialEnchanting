package aetherial.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.IItemDecorator;
import aetherial.integrity.AeIntegrity;
import aetherial.integrity.Integrity;

/**
 * Draws the integrity bar in the slot, directly under the durability bar.
 *
 * <p>Section 8 of the spec insists on the bar rather than leaving the number to the tooltip, and gives the
 * reason: the penalty for letting integrity run out is severe, and a figure that only appears on hover is
 * precisely what a player does not read until it is too late.
 *
 * <p><b>The position is fixed whether or not the durability bar is showing.</b> Moving it up into the free row
 * on an undamaged item was considered and rejected — a bar that jumps a row the first time an item takes damage
 * reads as a different bar appearing, which is the one thing this must not look like.
 */
public final class IntegrityBarDecorator implements IItemDecorator {
    @Override
    public boolean render(GuiGraphicsExtractor guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        Integrity integrity = AeIntegrity.on(stack).orElse(null);
        // Absence is the common case by a very long way -- every ordinary item in every slot on the screen --
        // so this returns before touching anything. An item with no pool must look exactly as it does without
        // this mod installed.
        if (integrity == null) {
            return false;
        }

        int left = xOffset + AeIntegrityDisplay.BAR_LEFT_INSET;
        int top = yOffset + AeIntegrityDisplay.BAR_TOP_INSET;
        int right = left + AeIntegrityDisplay.BAR_PIXELS;

        // Zero is a state, not the absence of one, and it has to look like it. Draining the violet to nothing
        // leaves a black row that reads as "no bar" from across a full inventory -- the first client test said
        // so -- which is exactly backwards for the one value that carries a penalty. So at zero the whole row
        // goes red: the signal arrives by something appearing rather than by something having disappeared,
        // which is the only version a player catches without looking for it.
        if (integrity.isDepleted()) {
            guiGraphics.fill(left, top, right, top + 1, AeIntegrityDisplay.DEPLETED_COLOUR);
            return false;
        }

        guiGraphics.fill(left, top, right, top + 1, AeIntegrityDisplay.BAR_BACKDROP);
        guiGraphics.fill(left, top, left + integrity.barWidth(AeIntegrityDisplay.BAR_PIXELS), top + 1,
            AeIntegrityDisplay.BAR_COLOUR);

        // Nothing here changes blending, depth or the bound texture -- these are two plain fills -- so the
        // handler does not have to reset state for whatever decorator runs after ours.
        return false;
    }
}
