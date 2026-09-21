package aetherial.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import aetherial.AeColours;
import aetherial.essence.AeEssence;
import aetherial.essence.EssenceLevels;
import aetherial.library.Library;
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
 * <h2>The second line under a row</h2>
 *
 * <p>A role the room has none of gets a second line naming <b>what it would unlock</b> — extraction, the
 * library, curse purging. Those are section 14's own table, not an invention: each operation component's
 * capability is decided there, and only the <i>order</i> they should be built in is open (still-open 30). So
 * the panel can answer "what do I not have yet" without answering "what should I build next", which is the
 * line it would have to invent.
 *
 * <p><b>No role the player already has repeats that reminder</b> — six of them would bury the figures this
 * screen exists to show. Two roles earn a different second line instead, and only because their count does not
 * answer the question a player actually has: Braziers say how far past the cap they reach, and Shelves say how
 * many books they hold. {@link #subLineFor} is the single rule for all three, because the panel's height is
 * computed from it before the constructor runs and two places deciding which rows are tall is how a panel draws
 * past its own background.
 */
public class AltarScreen extends AbstractContainerScreen<AltarMenu> {
    /**
     * Wide enough for the longest line the panel can produce.
     *
     * <p>That line is a dimmed figure — "2 (1.5 after walls)", about 93px — right-aligned against the
     * margin, beside the longest role name, "Aetherial Shelves" at about 88px. At the original 200 the
     * two met in the middle and the figure ran off the panel; the case never showed up in a quick test
     * because it needs a component that has actually been walled in.
     */
    private static final int PANEL_WIDTH = 216;

    /** Vanilla's own container palette, so an untextured panel still reads as a Minecraft screen. */
    private static final int PANEL_FILL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFFFFFFF;
    private static final int PANEL_DARK = 0xFF555555;

    private static final int TEXT = 0xFF404040;
    private static final int TEXT_ABSENT = 0xFF8B8B8B;

    private static final int ROW_HEIGHT = 12;

    /** The "unlocks…" line under an absent role. Tighter than a full row — it belongs to the line above it. */
    private static final int SUB_ROW_HEIGHT = 10;

    private static final int LEFT_MARGIN = 8;
    private static final int SUB_ROW_INDENT = 14;

    /** The gap above and below the rule that separates the room from the player. */
    private static final int SEPARATOR_GAP = 5;

    /** Vanilla's own inset-groove pair, which is what a divider inside a container panel is made of. */
    private static final int SEPARATOR_DARK = 0xFF8B8B8B;
    private static final int SEPARATOR_LIGHT = 0xFFFFFFFF;

    /**
     * The figure column's right edge, not its left.
     *
     * <p>Figures are right-aligned because their width varies by a factor of five — "2" against
     * "2 (1.5 after walls)" — and a fixed left edge has to be placed for the longest of them, which then
     * strands every short one in the middle of the panel. Aligning the right edge puts them all in one column
     * and lets the long ones grow into the empty space beside the role name instead of off the panel.
     */
    private static final int FIGURE_RIGHT = PANEL_WIDTH - LEFT_MARGIN;
    private static final int FIRST_ROW = 22;

    /** Matches the gap above the first row, so the panel is not visibly top-heavy. */
    private static final int BOTTOM_MARGIN = 12;

    /**
     * The player whose bank the essence line shows.
     *
     * <p>Taken from the inventory handed to the constructor rather than from {@code Minecraft.getInstance()}:
     * this is the same player the menu was opened for by construction, where the singleton is only the same
     * player in practice.
     */
    private final Player player;

    /**
     * <b>26.2 note:</b> {@code imageWidth} and {@code imageHeight} are {@code final} and are set through the
     * five-argument constructor. Every 1.21-era guide assigns them in the body, which no longer compiles.
     *
     * <p>That is also why the height is computed by a static rather than adjusted afterwards: the panel grows
     * by a line for every role that carries a second one, and there is no longer a field to correct once the
     * rows have been counted.
     */
    public AltarScreen(AltarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, PANEL_WIDTH, heightFor(menu.room()));
        this.player = inventory.player;
    }

    /**
     * How tall the panel has to be for this room: one row per role, plus a line for each one that is absent,
     * plus the separated essence line, which every room has.
     */
    private static int heightFor(RoomSurvey room) {
        return FIRST_ROW + rolesHeight(room) + SEPARATOR_GAP + 1 + SEPARATOR_GAP + ROW_HEIGHT + BOTTOM_MARGIN;
    }

    /** The role block's own height. Its own method because two other measurements are taken from its bottom. */
    private static int rolesHeight(RoomSurvey room) {
        int height = 0;
        for (ComponentRole role : ComponentRole.values()) {
            height += ROW_HEIGHT;
            if (subLineFor(role, room) != null) {
                height += SUB_ROW_HEIGHT;
            }
        }
        return height;
    }

    /**
     * The second line under a role's row, or {@code null} when it has none.
     *
     * <p>One rule rather than a growing pile of special cases, and the reason to keep it one is that the height
     * of the panel is computed from it before the constructor runs — two places deciding which rows are tall is
     * how a panel ends up drawing past its own background.
     *
     * <p>Three kinds of line, in order of precedence:
     *
     * <ul>
     *   <li><b>An absent role</b> says what the room is going without. Section 14's own table, and it beats
     *       everything below because a role you do not have has no figures worth qualifying.</li>
     *   <li><b>Braziers</b> say how far past the cap they reach. The count alone cannot answer it — the power
     *       curve diminishes, so four reach two levels and nine reach three, and nobody derives that from a
     *       tally. A walled-in Brazier reading {@code +0} beside a count of 1 is the whole obstruction lesson
     *       in one line, which is why it is drawn whatever the reach turns out to be.</li>
     *   <li><b>Shelves</b> say how many books they hold. Section 14's argument for linear storage is precisely
     *       that a player can count shelves and know their capacity, so the panel had better do the
     *       multiplication where they can see it.</li>
     * </ul>
     *
     * <p><b>The shelf line is capacity alone, not "used of capacity".</b> Nothing can file anything into a
     * library yet — the extraction ritual does not exist — so a used figure would be a permanent zero, and a
     * zero that cannot change is furniture implying an interaction that is not there. Capacity needs no library
     * on the client either: it is the shelf count times a constant, both of which the panel already has.
     */
    private static @Nullable Component subLineFor(ComponentRole role, RoomSurvey room) {
        if (room.count(role) == 0) {
            return Component.translatable("gui.aetherial.altar.unlocks." + role.componentName());
        }
        return switch (role) {
            case BRAZIER -> Component.translatable("gui.aetherial.altar.reach", String.valueOf(room.steps(role)));
            case SHELF -> Component.translatable("gui.aetherial.altar.shelf_capacity",
                String.valueOf(room.capacity(role, Library.BOOKS_PER_SHELF)));
            default -> null;
        };
    }

    /** The y of the rule under the role block, panel-relative. */
    private static int separatorY(RoomSurvey room) {
        return FIRST_ROW + rolesHeight(room) + SEPARATOR_GAP;
    }

    /** The y of the essence line, panel-relative. */
    private static int essenceY(RoomSurvey room) {
        return separatorY(room) + 1 + SEPARATOR_GAP;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);

        int left = this.leftPos;
        int top = this.topPos;

        // Absolute coordinates: extractBackground runs before the pose is translated for the labels.
        int height = this.getImageHeight();
        graphics.fill(left, top, left + PANEL_WIDTH, top + height, PANEL_FILL);
        graphics.horizontalLine(left, left + PANEL_WIDTH - 1, top, PANEL_LIGHT);
        graphics.verticalLine(left, top, top + height - 1, PANEL_LIGHT);
        graphics.horizontalLine(left, left + PANEL_WIDTH - 1, top + height - 1, PANEL_DARK);
        graphics.verticalLine(left + PANEL_WIDTH - 1, top, top + height - 1, PANEL_DARK);

        // The rule under the role block. Drawn here rather than beside the essence line it belongs to, because
        // extractBackground is the half of the screen whose coordinates are absolute -- extractLabels runs
        // inside a pose already translated by leftPos/topPos, and mixing the two conventions in one method is
        // how a divider ends up one panel-width to the left with nothing to explain it.
        int separator = top + separatorY(this.menu.room());
        graphics.horizontalLine(left + LEFT_MARGIN, left + PANEL_WIDTH - LEFT_MARGIN - 1, separator, SEPARATOR_DARK);
        graphics.horizontalLine(left + LEFT_MARGIN, left + PANEL_WIDTH - LEFT_MARGIN - 1, separator + 1,
            SEPARATOR_LIGHT);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, LEFT_MARGIN, 8, TEXT);

        RoomSurvey room = this.menu.room();
        int y = FIRST_ROW;

        for (ComponentRole role : ComponentRole.values()) {
            y = this.extractRoleRow(graphics, room, role, y);
        }

        this.extractEssenceRow(graphics, room);
    }

    /**
     * The player's essence bank — section 10's "the altar's GUI is where the pool is viewed and spent".
     *
     * <p><b>Below a rule, because it is a different kind of fact from everything above it.</b> Every other line
     * on this panel describes the room the player is standing in; this one describes the player, and follows
     * them to every other altar they ever build. Putting it in the same list would invite it to be read as
     * something this altar holds, which is precisely the misreading section 10 settled against.
     *
     * <p><b>Live, unlike the survey above it.</b> The room is a snapshot taken when the screen opened — see
     * {@code AltarMenu} — but the bank is a synced data attachment, so it is re-read every frame and is correct
     * the instant the server changes it. That asymmetry is worth knowing rather than hiding: the two figures on
     * this panel have different freshness, and the reason is that one costs a rescan and the other costs a
     * field read.
     *
     * <p><b>Not in the mod's violet.</b> That colour means "this is the thing to go and look at" and is spent
     * on the dimmed figure; a second violet number beside it would halve what the first one says. Essence gets
     * the ordinary text colour until it has something to warn about — which is the moment a ritual is priced
     * and the player cannot afford it, and no ritual has a price yet (still-open 28).
     *
     * <p><b>A level, not a point total</b>, because that is the unit essence is read in (settled 2026-09-21).
     * The HUD tank shows the same number, and both take it from {@link EssenceLevels} rather than computing it,
     * so the panel and the corner of the screen cannot disagree.
     */
    private void extractEssenceRow(GuiGraphicsExtractor graphics, RoomSurvey room) {
        int y = essenceY(room);
        int level = EssenceLevels.levelFor(AeEssence.balance(this.player));
        graphics.text(this.font, Component.translatable("gui.aetherial.altar.essence"), LEFT_MARGIN, y, TEXT);
        this.extractFigure(graphics, Component.literal(String.valueOf(level)), y, TEXT);
    }

    /**
     * One role's line: its name, how many the room has, and — for a role obstruction can dim — what they are
     * actually worth. An absent role gets a second line saying what it would unlock.
     *
     * <p>The effective figure is shown <b>only when it differs from the count</b>. A room with nothing walled
     * in would otherwise be a column of "4 (4.0)", which trains a player to stop reading the number at exactly
     * the moment it starts mattering.
     *
     * <p>A role on the capacity curve is never asked for one. {@link RoomSurvey#effectiveCount} would answer,
     * but section 14's rule is that storage is not the kind of quantity dimming describes, and showing a dimmed
     * shelf count would contradict the rule this panel exists to teach.
     *
     * @return the y of the next row, since an absent role takes two lines and a present one takes one.
     */
    private int extractRoleRow(GuiGraphicsExtractor graphics, RoomSurvey room, ComponentRole role, int y) {
        int count = room.count(role);
        Component name = Component.translatable("gui.aetherial.altar.role." + role.componentName());

        if (count == 0) {
            graphics.text(this.font, name, LEFT_MARGIN, y, TEXT_ABSENT);
            this.extractFigure(graphics, Component.translatable("gui.aetherial.altar.none"), y, TEXT_ABSENT);
            return this.extractSubLine(graphics, role, room, y);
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
        this.extractFigure(graphics, figure, y, dimmed ? 0xFF000000 | AeColours.AETHERIAL : TEXT);
        return this.extractSubLine(graphics, role, room, y);
    }

    /**
     * Draws this role's second line if it has one, and reports where the next row starts.
     *
     * <p>The one place a sub-line is drawn, so that it cannot get out of step with {@link #subLineFor}, which
     * is what the panel's height was computed from before this object existed.
     */
    private int extractSubLine(GuiGraphicsExtractor graphics, ComponentRole role, RoomSurvey room, int y) {
        Component subLine = subLineFor(role, room);
        if (subLine == null) {
            return y + ROW_HEIGHT;
        }
        graphics.text(this.font, subLine, LEFT_MARGIN + SUB_ROW_INDENT, y + ROW_HEIGHT - 2, TEXT_ABSENT);
        return y + ROW_HEIGHT + SUB_ROW_HEIGHT;
    }

    /** Draws one figure with its right edge on {@link #FIGURE_RIGHT}, whatever its width. */
    private void extractFigure(GuiGraphicsExtractor graphics, Component figure, int y, int colour) {
        graphics.text(this.font, figure, FIGURE_RIGHT - this.font.width(figure), y, colour);
    }
}
