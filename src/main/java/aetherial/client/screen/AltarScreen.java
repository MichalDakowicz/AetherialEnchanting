package aetherial.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import aetherial.AeColours;
import aetherial.menu.AltarMenu;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * Section 2's structure panel: what the room contains, and what obstruction has cost it.
 *
 * <p>Section 2 calls this feedback mandatory rather than a nicety, and gives the reason. Free placement has no
 * "pattern complete" moment, and dimming is invisible — a player who walls a Brazier in has no way to discover
 * that it now counts for a fraction, and would reasonably conclude the mod was broken rather than that their
 * architecture had a price. <b>The dimmed figure is the line this screen exists for</b>; the counts are only
 * what makes it legible.
 *
 * <p><b>Drawn rather than textured.</b> There is no panel image, because none of this mod's blocks have
 * textures yet and inventing a GUI sheet before the blocks have a look would be deciding the art style from the
 * least important surface. The panel is three fills and two bevel lines, which is what vanilla's own container
 * background is made of.
 *
 * <p><b>There is no "Inventory" label to suppress.</b> {@code extractLabels} is overridden without calling
 * {@code super}, so vanilla's title and inventory labels are never drawn at all — this screen has no slots, and
 * a screen that printed "Inventory" over empty panel would be furniture implying one.
 *
 * <p><b>Retained mode.</b> Nothing here draws immediately: {@code extractBackground} and {@code extractLabels}
 * submit through a {@link GuiGraphicsExtractor} and the game draws later. {@code extractLabels} runs inside a
 * pose already translated by {@code leftPos}/{@code topPos}, so every coordinate below is panel-relative —
 * §8 and §13 of the workspace API notes carry the whole of this.
 *
 * <h2>What it does not say</h2>
 *
 * <p>Section 2 also asks the panel to name <b>what is still missing for the next capability</b>, and that half
 * is not here. It cannot be: which component grants which operation, and in what order, is still-open question
 * 30, so a "you need X next" line would be inventing the progression rather than displaying it. The panel says
 * what is present and what it is worth, and a role the room has none of is listed as absent — which is the
 * weakest honest form of the same question.
 */
public class AltarScreen extends AbstractContainerScreen<AltarMenu> {
    private static final int PANEL_WIDTH = 200;

    /** Six roles at {@link #ROW_HEIGHT} from {@link #FIRST_ROW}, plus a bottom margin to match the top. */
    private static final int PANEL_HEIGHT = 106;

    /** Vanilla's own container palette, so an untextured panel still reads as a Minecraft screen. */
    private static final int PANEL_FILL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFFFFFFF;
    private static final int PANEL_DARK = 0xFF555555;

    private static final int TEXT = 0xFF404040;
    private static final int TEXT_ABSENT = 0xFF8B8B8B;

    private static final int ROW_HEIGHT = 12;
    private static final int LEFT_MARGIN = 8;
    private static final int FIRST_ROW = 22;

    /**
     * <b>26.2 note:</b> {@code imageWidth} and {@code imageHeight} are {@code final} and are set through the
     * five-argument constructor. Every 1.21-era guide assigns them in the body, which no longer compiles.
     */
    public AltarScreen(AltarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, PANEL_WIDTH, PANEL_HEIGHT);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);

        int left = this.leftPos;
        int top = this.topPos;

        // Absolute coordinates: extractBackground runs before the pose is translated for the labels.
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, PANEL_FILL);
        graphics.horizontalLine(left, left + PANEL_WIDTH - 1, top, PANEL_LIGHT);
        graphics.verticalLine(left, top, top + PANEL_HEIGHT - 1, PANEL_LIGHT);
        graphics.horizontalLine(left, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, PANEL_DARK);
        graphics.verticalLine(left + PANEL_WIDTH - 1, top, top + PANEL_HEIGHT - 1, PANEL_DARK);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, LEFT_MARGIN, 8, TEXT);

        RoomSurvey room = this.menu.room();
        int y = FIRST_ROW;

        for (ComponentRole role : ComponentRole.values()) {
            this.extractRoleRow(graphics, room, role, y);
            y += ROW_HEIGHT;
        }
    }

    /**
     * One role's line: its name, how many the room has, and — for a role obstruction can dim — what they are
     * actually worth.
     *
     * <p>The effective figure is shown <b>only when it differs from the count</b>. A room with nothing walled
     * in would otherwise be a column of "4 (4.0)", which trains a player to stop reading the number at exactly
     * the moment it starts mattering.
     *
     * <p>A role on the capacity curve is never asked for one. {@link RoomSurvey#effectiveCount} would answer,
     * but {@code strength} would throw — section 14's rule is that storage is not the kind of quantity dimming
     * describes, and showing a dimmed shelf count would contradict the rule this panel is meant to teach.
     */
    private void extractRoleRow(GuiGraphicsExtractor graphics, RoomSurvey room, ComponentRole role, int y) {
        int count = room.count(role);
        Component name = Component.translatable("gui.aetherial.altar.role." + role.componentName());

        if (count == 0) {
            graphics.text(this.font, name, LEFT_MARGIN, y, TEXT_ABSENT);
            graphics.text(this.font, Component.translatable("gui.aetherial.altar.none"),
                LEFT_MARGIN + 120, y, TEXT_ABSENT);
            return;
        }

        graphics.text(this.font, name, LEFT_MARGIN, y, TEXT);

        // Compared with a tolerance rather than with !=, because the effective count is a sum of doubles and an
        // unobstructed room lands on 4.0000000001 often enough to matter. A room with nothing walled in must
        // read as a plain count.
        boolean dimmed = role.isDimmedByObstruction() && room.effectiveCount(role) < count - 0.001;

        Component figure;
        if (dimmed) {
            // Formatted here rather than passed as a number: Minecraft's translation formatting understands
            // %s and %1$s only, so a "%.1f" in the language file would print literally. §13 of the API notes.
            figure = Component.translatable("gui.aetherial.altar.dimmed",
                String.valueOf(count), String.format("%.1f", room.effectiveCount(role)));
        } else {
            figure = Component.literal(String.valueOf(count));
        }

        // The dimmed figure takes the mod's own violet, because it is the one thing on this panel a player is
        // meant to go and look at. AeColours is the single home for that value -- see still-open 24. The alpha
        // byte is added here because AeColours holds RGB without it, which is what the tooltip tint wants.
        graphics.text(this.font, figure, LEFT_MARGIN + 120, y,
            dimmed ? 0xFF000000 | AeColours.AETHERIAL : TEXT);
    }
}
