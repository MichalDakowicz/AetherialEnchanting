package aetherial.menu;

import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * Where everything on the altar screen sits, in panel-relative pixels.
 *
 * <p><b>It exists because two classes have to agree.</b> The menu places slots and the screen draws rows, and
 * until extraction there was nothing to place — so the arithmetic lived in the screen where it was used. A slot
 * whose position the server computed one way and the client drew another way is an item that appears to be
 * somewhere other than where it can be clicked, and there is no test that catches it and no crash when it
 * happens.
 *
 * <p><b>The panel's height cannot change while it is open.</b> {@code imageHeight} is final at 26.2 — see
 * {@code AltarScreen}'s constructor note — and the number of enchantments on the item in the slot changes
 * whenever the player puts a different one in. So the extraction block is sized for {@link #MAX_ROWS} and no
 * more, and an item carrying more than that shows the first {@link #MAX_ROWS} of a list sorted by enchantment
 * id. That is a real limitation rather than a hidden one: it is stated here, the order is deterministic so the
 * same item always shows the same rows, and the fix when it matters is a scroll control rather than a taller
 * panel.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule — this is arithmetic, and it
 * has to be the same arithmetic on both logical sides.
 */
public final class AltarLayout {
    /** Wide enough for the longest line the structure panel can produce. See {@code AltarScreen}. */
    public static final int PANEL_WIDTH = 216;

    public static final int LEFT_MARGIN = 8;
    public static final int ROW_HEIGHT = 12;

    /** The "unlocks…" line under an absent role. Tighter than a full row — it belongs to the line above it. */
    public static final int SUB_ROW_HEIGHT = 10;

    /** The gap above and below a rule. */
    public static final int SEPARATOR_GAP = 5;

    public static final int FIRST_ROW = 22;

    /** Matches the gap above the first row, so the panel is not visibly top-heavy. */
    public static final int BOTTOM_MARGIN = 8;

    /** Vanilla's slot: 16 pixels of item in an 18-pixel well. */
    public static final int SLOT = 18;

    /**
     * How many of the item's enchantments the panel can show at once.
     *
     * <p>Six, which covers everything vanilla can put on one item through ordinary play and leaves room for one
     * of ours beside it. See the class javadoc for why it is a fixed number at all.
     */
    public static final int MAX_ROWS = 6;

    /** The extraction block's own header line, above the slot and the rows. */
    private static final int HEADER_HEIGHT = ROW_HEIGHT;

    /** The commit button, and the gap above it. */
    public static final int BUTTON_HEIGHT = 16;

    private static final int BUTTON_GAP = 4;

    /** The nine-wide inventory grid, which is what fixes the player block's width. */
    private static final int INVENTORY_WIDTH = 9 * SLOT;

    /** Three rows, a gap, and the hotbar — vanilla's own spacing. */
    private static final int INVENTORY_HEIGHT = 3 * SLOT + 4 + SLOT;

    /** The gap between the extraction block and the player's own inventory. */
    private static final int INVENTORY_GAP = 8;

    private AltarLayout() {}

    /**
     * Whether this role's row carries a second line.
     *
     * <p><b>The rule, with the text left to the screen.</b> The panel's height is computed from this before the
     * screen object exists, so a second place deciding which rows are tall is how a panel draws past its own
     * background. The screen's {@code subLineFor} returns text exactly when this returns true.
     */
    public static boolean hasSubLine(ComponentRole role, RoomSurvey room) {
        return room.count(role) == 0 || role == ComponentRole.BRAZIER || role == ComponentRole.SHELF;
    }

    /** The role block's own height. Two other measurements are taken from its bottom. */
    public static int rolesHeight(RoomSurvey room) {
        int height = 0;
        for (ComponentRole role : ComponentRole.values()) {
            height += ROW_HEIGHT + (hasSubLine(role, room) ? SUB_ROW_HEIGHT : 0);
        }
        return height;
    }

    /** The rule under the role block. */
    public static int separatorY(RoomSurvey room) {
        return FIRST_ROW + rolesHeight(room) + SEPARATOR_GAP;
    }

    /** The player's essence, which is the last line about anything other than this ritual. */
    public static int essenceY(RoomSurvey room) {
        return separatorY(room) + 1 + SEPARATOR_GAP;
    }

    /** The rule between the room's figures and the ritual itself. */
    public static int ritualSeparatorY(RoomSurvey room) {
        return essenceY(room) + ROW_HEIGHT + SEPARATOR_GAP;
    }

    /** "Extraction", and what this room can pull in one go. */
    public static int extractionHeaderY(RoomSurvey room) {
        return ritualSeparatorY(room) + 1 + SEPARATOR_GAP;
    }

    /** The top-left of the item well. */
    public static int slotY(RoomSurvey room) {
        return extractionHeaderY(room) + HEADER_HEIGHT;
    }

    public static int slotX() {
        return LEFT_MARGIN;
    }

    /** The first enchantment row, level with the slot so the two read as one statement. */
    public static int firstCandidateY(RoomSurvey room) {
        return slotY(room);
    }

    /** Rows start clear of the well rather than under it, so a long name has the whole panel to run into. */
    public static int candidateX() {
        return LEFT_MARGIN + SLOT + 6;
    }

    public static int candidateY(RoomSurvey room, int index) {
        return firstCandidateY(room) + index * ROW_HEIGHT;
    }

    /** The commit button's top, below whichever is taller: the rows or the well. */
    public static int buttonY(RoomSurvey room) {
        return firstCandidateY(room) + Math.max(MAX_ROWS * ROW_HEIGHT, SLOT) + BUTTON_GAP;
    }

    public static int buttonX() {
        return LEFT_MARGIN;
    }

    public static int buttonWidth() {
        return PANEL_WIDTH - 2 * LEFT_MARGIN;
    }

    /** The player's own inventory, centred on the panel rather than on vanilla's 176. */
    public static int inventoryX() {
        return (PANEL_WIDTH - INVENTORY_WIDTH) / 2;
    }

    public static int inventoryY(RoomSurvey room) {
        return buttonY(room) + BUTTON_HEIGHT + INVENTORY_GAP;
    }

    /** How tall the whole screen is for this room. The one answer, asked by the constructor. */
    public static int height(RoomSurvey room) {
        return inventoryY(room) + INVENTORY_HEIGHT + BOTTOM_MARGIN;
    }
}
