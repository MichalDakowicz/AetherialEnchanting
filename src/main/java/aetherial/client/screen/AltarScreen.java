package aetherial.client.screen;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import aetherial.AeColours;
import aetherial.essence.AeEssence;
import aetherial.essence.EssenceLevels;
import aetherial.extract.AeExtraction;
import aetherial.extract.AePurse;
import aetherial.extract.ExtractionCost;
import aetherial.extract.ExtractionVerdict;
import aetherial.library.Library;
import aetherial.menu.AltarLayout;
import aetherial.menu.AltarMenu;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * Section 2's structure panel, and section 5's extraction under it.
 *
 * <p>Section 2 calls this feedback mandatory rather than a nicety, and gives the reason. Free placement has no
 * "pattern complete" moment, and dimming is invisible — a player who walls a Brazier in has no way to discover
 * that it now counts for a fraction, and would reasonably conclude the mod was broken rather than that their
 * architecture had a price. <b>The dimmed figure is the line this screen exists for</b>; the counts are only
 * what makes it legible.
 *
 * <p><b>Drawn rather than textured.</b> There is no panel image, because none of this mod's blocks have
 * textures yet and inventing a GUI sheet before the blocks have a look would be deciding the art style from the
 * least important surface. The panel is fills and bevel lines, which is what vanilla's own container background
 * is made of — and now so are the slot wells, drawn from {@link #extractWell} for the same reason.
 *
 * <p><b>Retained mode.</b> Nothing here draws immediately: {@code extractBackground} and {@code extractLabels}
 * submit through a {@link GuiGraphicsExtractor} and the game draws later. {@code extractLabels} runs inside a
 * pose already translated by {@code leftPos}/{@code topPos}, so its coordinates are panel-relative while
 * {@code extractBackground}'s are absolute — §8 and §13 of the workspace API notes carry the whole of this.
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
 * many books they hold. The <i>rule</i> for which rows are tall lives in {@link AltarLayout#hasSubLine} rather
 * than here, because the panel's height is computed from it before this object exists; {@link #subLineFor}
 * supplies the text and answers for exactly the same rows.
 *
 * <h2>The extraction block</h2>
 *
 * <p>The item in the well, one row per enchantment it carries, and a commit. <b>Ticking is client-side and the
 * whole selection travels on the click</b> — see {@code AltarMenu}, which owns that decision and the bitmask
 * that carries it. Nothing here is authoritative: the verdict drawn under the rows is computed from the same
 * numbers the server has, so that the sentence a player reads is the one the server will act on, but the server
 * reaches its own and the button is only ever a request.
 */
public class AltarScreen extends AbstractContainerScreen<AltarMenu> {
    /** Vanilla's own container palette, so an untextured panel still reads as a Minecraft screen. */
    private static final int PANEL_FILL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFFFFFFF;
    private static final int PANEL_DARK = 0xFF555555;

    /** A slot well is the panel's bevel turned inside out: dark on top and left, light on bottom and right. */
    private static final int WELL_FILL = 0xFF8B8B8B;

    private static final int TEXT = 0xFF404040;
    private static final int TEXT_ABSENT = 0xFF8B8B8B;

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
    private static final int FIGURE_RIGHT = AltarLayout.PANEL_WIDTH - AltarLayout.LEFT_MARGIN;

    /** How wide a row's tick box is, including the gap after it. */
    private static final int TICK = 9;

    /**
     * The player whose bank the essence line shows.
     *
     * <p>Taken from the inventory handed to the constructor rather than from {@code Minecraft.getInstance()}:
     * this is the same player the menu was opened for by construction, where the singleton is only the same
     * player in practice.
     */
    private final Player player;

    /**
     * Which rows are ticked, one bit per candidate.
     *
     * <p>Client-side and transient by design — see {@code AltarMenu}. It is cleared whenever the item in the
     * well changes, because a bit index means "the nth enchantment on the item in the slot" and that sentence
     * stops being true the moment the slot does.
     */
    private int selection;

    /** What was in the well last frame, so {@link #selection} can notice the item changing under it. */
    private ItemStack lastSeen = ItemStack.EMPTY;

    private @Nullable Button commit;

    /**
     * <b>26.2 note:</b> {@code imageWidth} and {@code imageHeight} are {@code final} and are set through the
     * five-argument constructor. Every 1.21-era guide assigns them in the body, which no longer compiles.
     *
     * <p>That is also why the height comes from a static in {@link AltarLayout} rather than being adjusted
     * afterwards: the panel grows by a line for every role that carries a second one, and there is no longer a
     * field to correct once the rows have been counted.
     */
    public AltarScreen(AltarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, AltarLayout.PANEL_WIDTH, AltarLayout.height(menu.room()));
        this.player = inventory.player;
    }

    @Override
    protected void init() {
        super.init();
        this.commit = Button.builder(Component.translatable("gui.aetherial.altar.extract"), button -> this.commit())
            .bounds(this.leftPos + AltarLayout.buttonX(),
                this.topPos + AltarLayout.buttonY(this.menu.room()),
                AltarLayout.buttonWidth(), AltarLayout.BUTTON_HEIGHT)
            .build();
        this.addRenderableWidget(this.commit);
    }

    /**
     * Keeps the tick boxes and the button honest between frames.
     *
     * <p>Two things can go stale without anyone clicking: the item in the well can be swapped, which makes
     * every bit in {@link #selection} mean something else, and the verdict can change because the server took
     * essence for something happening elsewhere. Both are cheap to re-derive and expensive to get wrong, so
     * they are re-derived every tick rather than invalidated on events.
     */
    @Override
    public void containerTick() {
        super.containerTick();

        ItemStack inWell = this.menu.input();
        if (!ItemStack.matches(inWell, this.lastSeen)) {
            this.lastSeen = inWell.copy();
            this.selection = 0;
        }
        if (this.commit != null) {
            this.commit.active = this.verdict().allowed();
        }
    }

    /**
     * The same decision the server will make, from the same numbers.
     *
     * <p>Drawn rather than acted on. The client has everything it needs — the stack is in a synced slot, the
     * room and the library's used count came through the open buffer, and essence and experience are synced
     * player state — so it can say the sentence without asking. What it must never do is <i>believe</i> it:
     * {@code AeExtraction.perform} runs the whole check again against the real world before it moves anything.
     */
    private ExtractionVerdict verdict() {
        List<AeExtraction.Candidate> chosen = this.menu.chosen(this.selection);
        RoomSurvey room = this.menu.room();
        int capacity = room.capacity(ComponentRole.SHELF, Library.BOOKS_PER_SHELF);

        return ExtractionVerdict.decide(
            !this.menu.input().isEmpty(),
            AeExtraction.choiceOf(this.menu.candidates(), chosen),
            AeExtraction.allowance(room),
            Math.max(0, capacity - this.menu.librarySize()),
            AeExtraction.priceOf(AePurse.reading(this.player), chosen));
    }

    private void commit() {
        if (this.selection != 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, this.selection);
        }
    }

    /**
     * Ticking a row.
     *
     * <p>Handled here rather than with a widget per row because the rows come and go with the item in the well,
     * and a screen that added and removed six buttons every time a player swapped a pickaxe would be rebuilding
     * its widget list in {@code containerTick}. A hit test against a rectangle the layout already knows is the
     * smaller thing.
     *
     * <p>A row the altar can never take — a curse, an over-cap level — is drawn and is <b>not</b> tickable. The
     * verdict has a sentence for each, but making them unclickable means the player meets that sentence by
     * reading rather than by being refused.
     *
     * <p><b>26.2 note:</b> the signature is {@code mouseClicked(MouseButtonEvent, boolean)}. The 1.21-era
     * {@code (double, double, int)} still compiles as a method of its own and simply never runs, which is the
     * worst failure mode a rename can have — {@code @Override} is what turns it into a build error.
     */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        List<AeExtraction.Candidate> all = this.menu.candidates();
        int rows = Math.min(all.size(), AltarLayout.MAX_ROWS);
        RoomSurvey room = this.menu.room();

        for (int index = 0; index < rows; index++) {
            int rowY = this.topPos + AltarLayout.candidateY(room, index);
            int rowX = this.leftPos + AltarLayout.candidateX();
            boolean inside = event.x() >= rowX && event.x() < this.leftPos + FIGURE_RIGHT
                && event.y() >= rowY - 1 && event.y() < rowY + AltarLayout.ROW_HEIGHT - 1;

            if (inside && all.get(index).takeable()) {
                this.selection ^= 1 << index;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /**
     * The second line under a role's row, or {@code null} when it has none.
     *
     * <p>Answers for exactly the rows {@link AltarLayout#hasSubLine} calls tall, which is what stops the panel
     * drawing past its own background — the height was computed from that predicate before this object existed.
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
     * <p><b>The shelf line is used-of-capacity now that something can fill it.</b> It was capacity alone while
     * nothing could file anything, because a used figure would have been a permanent zero — furniture implying
     * an interaction that was not there. Extraction is that interaction, so the figure moves.
     */
    private @Nullable Component subLineFor(ComponentRole role, RoomSurvey room) {
        if (!AltarLayout.hasSubLine(role, room)) {
            return null;
        }
        if (room.count(role) == 0) {
            return Component.translatable("gui.aetherial.altar.unlocks." + role.componentName());
        }
        return switch (role) {
            case BRAZIER -> Component.translatable("gui.aetherial.altar.reach", String.valueOf(room.steps(role)));
            case SHELF -> Component.translatable("gui.aetherial.altar.shelf_capacity",
                String.valueOf(this.menu.librarySize()),
                String.valueOf(room.capacity(role, Library.BOOKS_PER_SHELF)));
            default -> null;
        };
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);

        int left = this.leftPos;
        int top = this.topPos;
        RoomSurvey room = this.menu.room();

        // Absolute coordinates: extractBackground runs before the pose is translated for the labels.
        int height = this.getImageHeight();
        graphics.fill(left, top, left + AltarLayout.PANEL_WIDTH, top + height, PANEL_FILL);
        graphics.horizontalLine(left, left + AltarLayout.PANEL_WIDTH - 1, top, PANEL_LIGHT);
        graphics.verticalLine(left, top, top + height - 1, PANEL_LIGHT);
        graphics.horizontalLine(left, left + AltarLayout.PANEL_WIDTH - 1, top + height - 1, PANEL_DARK);
        graphics.verticalLine(left + AltarLayout.PANEL_WIDTH - 1, top, top + height - 1, PANEL_DARK);

        // The two rules, drawn here rather than beside the lines they belong to, because extractBackground is
        // the half of the screen whose coordinates are absolute -- extractLabels runs inside a pose already
        // translated by leftPos/topPos, and mixing the two conventions in one method is how a divider ends up
        // one panel-width to the left with nothing to explain it.
        this.extractRule(graphics, left, top + AltarLayout.separatorY(room));
        this.extractRule(graphics, left, top + AltarLayout.ritualSeparatorY(room));

        // Every slot gets a well, the altar's and the player's alike. Drawn from the menu's own slot list
        // rather than from the layout, so a slot that moved and a well that did not is impossible.
        for (Slot slot : this.menu.slots) {
            this.extractWell(graphics, left + slot.x - 1, top + slot.y - 1);
        }
    }

    private void extractRule(GuiGraphicsExtractor graphics, int left, int y) {
        int from = left + AltarLayout.LEFT_MARGIN;
        int to = left + AltarLayout.PANEL_WIDTH - AltarLayout.LEFT_MARGIN - 1;
        graphics.horizontalLine(from, to, y, SEPARATOR_DARK);
        graphics.horizontalLine(from, to, y + 1, SEPARATOR_LIGHT);
    }

    /** One 18×18 slot well: the panel's own bevel, turned inside out. */
    private void extractWell(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + AltarLayout.SLOT, y + AltarLayout.SLOT, WELL_FILL);
        graphics.horizontalLine(x, x + AltarLayout.SLOT - 1, y, PANEL_DARK);
        graphics.verticalLine(x, y, y + AltarLayout.SLOT - 1, PANEL_DARK);
        graphics.horizontalLine(x, x + AltarLayout.SLOT - 1, y + AltarLayout.SLOT - 1, PANEL_LIGHT);
        graphics.verticalLine(x + AltarLayout.SLOT - 1, y, y + AltarLayout.SLOT - 1, PANEL_LIGHT);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, AltarLayout.LEFT_MARGIN, 8, TEXT);

        RoomSurvey room = this.menu.room();
        int y = AltarLayout.FIRST_ROW;

        for (ComponentRole role : ComponentRole.values()) {
            y = this.extractRoleRow(graphics, room, role, y);
        }

        this.extractEssenceRow(graphics, room);
        this.extractRitual(graphics, room);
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
     * the instant the server changes it. That asymmetry is worth knowing rather than hiding: the figures on
     * this panel have different freshness, and the reason is that some cost a rescan and one costs a field read.
     *
     * <p><b>A level, not a point total</b>, because that is the unit essence is read in (settled 2026-09-21).
     * The HUD tank shows the same number, and both take it from {@link EssenceLevels} rather than computing it,
     * so the panel and the corner of the screen cannot disagree.
     */
    private void extractEssenceRow(GuiGraphicsExtractor graphics, RoomSurvey room) {
        int y = AltarLayout.essenceY(room);
        int level = EssenceLevels.levelFor(AeEssence.balance(this.player));
        graphics.text(this.font, Component.translatable("gui.aetherial.altar.essence"),
            AltarLayout.LEFT_MARGIN, y, TEXT);
        this.extractFigure(graphics, Component.literal(String.valueOf(level)), y, TEXT);
    }

    /**
     * Section 5's extraction: a header saying how many this room can pull, the rows, and the price or the
     * refusal.
     *
     * <p><b>The header states the allowance even when it is zero</b>, which is the same argument the Brazier's
     * reach line makes: a room with one walled-in Unbinding Stone and a room with none are different situations
     * and the player has to be able to tell them apart. The role list above already says "no extraction" when
     * there is no stone at all; this says what the stones there are actually come to.
     */
    private void extractRitual(GuiGraphicsExtractor graphics, RoomSurvey room) {
        int headerY = AltarLayout.extractionHeaderY(room);
        graphics.text(this.font, Component.translatable("gui.aetherial.altar.extraction"),
            AltarLayout.LEFT_MARGIN, headerY, TEXT);
        this.extractFigure(graphics, Component.translatable("gui.aetherial.altar.per_ritual",
            String.valueOf(AeExtraction.allowance(room))), headerY, TEXT_ABSENT);

        List<AeExtraction.Candidate> all = this.menu.candidates();
        int rows = Math.min(all.size(), AltarLayout.MAX_ROWS);
        for (int index = 0; index < rows; index++) {
            this.extractCandidateRow(graphics, room, all.get(index), index);
        }

        this.extractPriceOrRefusal(graphics, room);
    }

    /**
     * One enchantment on the item: a tick box, its name and level, and what pulling it costs.
     *
     * <p>A curse or an over-cap level is drawn greyed with no box. It is <b>listed rather than hidden</b>
     * because a player who cannot see the curse on their found sword cannot understand why the altar will not
     * touch it, and section 6 wants them to go looking for the operation that will.
     */
    private void extractCandidateRow(GuiGraphicsExtractor graphics, RoomSurvey room,
                                     AeExtraction.Candidate candidate, int index) {
        int x = AltarLayout.candidateX();
        int y = AltarLayout.candidateY(room, index);
        boolean takeable = candidate.takeable();
        boolean ticked = (this.selection & (1 << index)) != 0;

        if (takeable) {
            graphics.fill(x, y - 1, x + TICK - 2, y + TICK - 3, ticked ? PANEL_DARK : WELL_FILL);
        }

        Component name = candidate.enchantment().value().description();
        graphics.text(this.font, name, x + TICK, y, takeable ? TEXT : TEXT_ABSENT);

        Component right = candidate.curse()
            ? Component.translatable("gui.aetherial.altar.curse")
            : candidate.overCap()
                ? Component.translatable("gui.aetherial.altar.over_cap")
                : Component.translatable("gui.aetherial.altar.row_price",
                    String.valueOf(ExtractionCost.essenceFor(candidate.level())),
                    String.valueOf(ExtractionCost.experienceFor(candidate.level())));

        // A refused row's marker takes the mod's violet rather than the grey its name does: grey says "not
        // available" and the marker is saying "there is another way to do this", which is a thing to go and
        // look at. AeColours is the single home for that value -- still-open 24.
        this.extractFigure(graphics, right, y, takeable ? TEXT_ABSENT : 0xFF000000 | AeColours.AETHERIAL);
    }

    /** What the selection costs, or the one sentence saying why it cannot be paid. */
    private void extractPriceOrRefusal(GuiGraphicsExtractor graphics, RoomSurvey room) {
        ExtractionVerdict verdict = this.verdict();
        int y = AltarLayout.buttonY(room) - AltarLayout.ROW_HEIGHT;

        if (verdict.allowed()) {
            int[] levels = this.menu.chosen(this.selection).stream()
                .mapToInt(AeExtraction.Candidate::level).toArray();
            graphics.text(this.font, Component.translatable("gui.aetherial.altar.price",
                String.valueOf(ExtractionCost.essenceForAll(levels)),
                String.valueOf(ExtractionCost.experienceForAll(levels))),
                AltarLayout.LEFT_MARGIN, y, TEXT);
            return;
        }

        graphics.text(this.font,
            Component.translatable("gui.aetherial.altar.refused." + verdict.name().toLowerCase(Locale.ROOT)),
            AltarLayout.LEFT_MARGIN, y, TEXT_ABSENT);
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
            graphics.text(this.font, name, AltarLayout.LEFT_MARGIN, y, TEXT_ABSENT);
            this.extractFigure(graphics, Component.translatable("gui.aetherial.altar.none"), y, TEXT_ABSENT);
            return this.extractSubLine(graphics, role, room, y);
        }

        graphics.text(this.font, name, AltarLayout.LEFT_MARGIN, y, TEXT);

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
     * answers for exactly the rows {@link AltarLayout#hasSubLine} made tall.
     */
    private int extractSubLine(GuiGraphicsExtractor graphics, ComponentRole role, RoomSurvey room, int y) {
        Component subLine = this.subLineFor(role, room);
        if (subLine == null) {
            return y + AltarLayout.ROW_HEIGHT;
        }
        graphics.text(this.font, subLine, AltarLayout.LEFT_MARGIN + 14, y + AltarLayout.ROW_HEIGHT - 2,
            TEXT_ABSENT);
        return y + AltarLayout.ROW_HEIGHT + AltarLayout.SUB_ROW_HEIGHT;
    }

    /** Draws one figure with its right edge on {@link #FIGURE_RIGHT}, whatever its width. */
    private void extractFigure(GuiGraphicsExtractor graphics, Component figure, int y, int colour) {
        graphics.text(this.font, figure, FIGURE_RIGHT - this.font.width(figure), y, colour);
    }
}
