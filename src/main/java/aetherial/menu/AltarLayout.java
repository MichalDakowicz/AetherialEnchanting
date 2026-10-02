package aetherial.menu;

/**
 * Where everything on the altar screen sits, in panel-relative pixels.
 *
 * <p><b>It exists because two classes have to agree.</b> The menu places slots and the screen draws rows, and
 * until extraction there was nothing to place — so the arithmetic lived in the screen where it was used. A slot
 * whose position the server computed one way and the client drew another way is an item that appears to be
 * somewhere other than where it can be clicked, and there is no test that catches it and no crash when it
 * happens.
 *
 * <h2>The height budget that led to the tabbed design</h2>
 *
 * <p>Minecraft's automatic GUI scale guarantees a screen of <b>at least 320×240</b>, and vanilla's tallest
 * container — the double chest — is 222 tall. The first version of this panel was <b>324 to 384 tall</b>
 * depending on how many roles carried a second line, so it simply did not fit, which is how the constraint was
 * found. Stacked, the three things the altar wants to show come to 368:
 *
 * <ul>
 *   <li>the structure panel with a second line per role, 150;
 *   <li>the extraction ritual, 104;
 *   <li>the player's own inventory, 84 in the original spacing;
 *   <li>plus a title and margins, 30.
 * </ul>
 *
 * <p><b>Any two of those fit and all three do not</b>, side by side or otherwise. The
 * room and rituals became <b>separate pages on an outer icon rail</b> rather than one long column.
 * And each role's qualifier moved <b>onto its own line</b>, folded into the right-hand figure, which costs the
 * two-line layout and keeps every word.
 *
 * <p>The approved artwork is <b>{@value #PANEL_WIDTH}×264</b> at today's six roles. It needs at least a
 * 480×270 GUI area, wider than Minecraft's guaranteed minimum. It gives the player's
 * equipment and model their own group beside the inventory grid, with the stone background visible around both.
 * The panel no longer changes size with the room's contents.
 *
 * <p><b>The worked item sits in the common header</b>, so it stays visible on every page. It is the altar's
 * subject, not one page's field, and a slot that vanished when the player
 * looked at their room would be a slot they could still click on by accident.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule — this is arithmetic, and it
 * has to be the same arithmetic on both logical sides.
 */
public final class AltarLayout {
    /** The approved pixel-art panel, with an inset altar chamber and the player's equipment beside the grid. */
    public static final int PANEL_WIDTH = 340;

    /** Text and controls sit ten pixels inside the altar chamber's left edge. */
    public static final int LEFT_MARGIN = 28;
    public static final int ROW_HEIGHT = 12;

    /** The gap above and below a rule. */
    public static final int SEPARATOR_GAP = 5;

    /** Vanilla's slot: 16 pixels of item in an 18-pixel well. */
    public static final int SLOT = 18;

    private static final int TITLE_Y = 8;

    /** The worked item's header row; mode tabs sit outside the panel on a vertical rail. */
    private static final int TAB_ROW_Y = 20;

    public static final int TAB_HEIGHT = 28;

    public static final int TAB_WIDTH = 27;

    private static final int TAB_GAP = 2;
    public static final int TAB_OUTSIDE_GAP = 3;

    /** JEI's default ingredient list lives on the right; reserve enough GUI pixels to keep our rail clear of it. */
    public static final int JEI_RIGHT_INSET = 56;

    /** Where either page starts. Both begin at the same y, so switching tabs does not move the eye. */
    private static final int CONTENT_TOP = 45;

    /**
     * How many of the item's enchantments the extraction page can show at once.
     *
     * <p>Six, which covers everything vanilla can put on one item through ordinary play and leaves room for one
     * of ours beside it. An item carrying more shows the first six of a list sorted by enchantment id — a real
     * limitation rather than a hidden one: the order is deterministic, so the same item always shows the same
     * rows, and the fix when it matters is a scroll control rather than a taller panel, which there is no room
     * for.
     */
    public static final int MAX_ROWS = 6;

    public static final int BUTTON_HEIGHT = 16;

    /** Narrow and right-aligned, so the price or the refusal has the rest of the line to itself. */
    public static final int BUTTON_WIDTH = 80;

    /** The approved drawing brings the hotbar two pixels closer than vanilla's four-pixel gap. */
    private static final int HOTBAR_GAP = 2;
    private static final int INVENTORY_HEIGHT = 4 * SLOT + HOTBAR_GAP;

    /** Leaves the inventory at y=170 while the ritual controls use more of the chamber below. */
    private static final int INVENTORY_GAP = 25;

    private static final int BOTTOM_MARGIN = 20;

    private AltarLayout() {}

    /** Pages in save order; append new pages so saved ordinals keep their meaning. */
    public enum Page {
        /** Section 2's structure panel: what the room contains, and what obstruction has cost it. */
        ROOM,

        /** Ordinary ritual-book supply and the searchable enchantments held by nearby shelves. */
        STORAGE,

        /** Section 5's ritual: the item, its enchantments, the price, the commit. */
        EXTRACTION,

        /** Freely chosen enchantments, with their exact level and pedestal recipe visible before paying. */
        INSCRIPTION,

        /** The same reference chapters available in the handheld guidebook. */
        GUIDE,

        /**
         * Vanilla's enchanting table, with the room as its bookshelves: three offers, every enchantment each will
         * give, a reroll. Appended rather than placed beside Inscription in the enum, because the ordinal is saved
         * on the altar — the rail order is {@link #RAIL}'s, not this one's.
         */
        ENCHANTING,

        /** Material and essence repair, including Phantom Mantle's separate wing wear. */
        REPAIR,

        /** Explicit recipes for the craftable findable artifacts. */
        ARTIFACTS
    }

    /**
     * The pages bottom to top, as the rail draws them.
     *
     * <p><b>Its own order rather than the enum's</b>, since the enum is save order and only ever grows at the end.
     * The Enchanting page sits beside Inscription, the other page that puts enchantments on, and the Guide stays at
     * the top of the rail where it has always been.
     */
    private static final Page[] RAIL = {
        Page.ROOM, Page.STORAGE, Page.EXTRACTION, Page.REPAIR, Page.INSCRIPTION, Page.ARTIFACTS, Page.ENCHANTING, Page.GUIDE
    };

    /**
     * How tall one enchanting offer is: its enchantments on one line, and what skipping its requirement costs.
     * Twenty, so the altar's fourth offer fits above the action line beside vanilla's three.
     */
    public static final int OFFER_HEIGHT = 20;

    public static int titleY() {
        return TITLE_Y;
    }

    /** The allowance figure shares the title's line, which is the only spare space on the page. */
    public static int allowanceY() {
        return TITLE_Y;
    }

    public static int totalWidth() {
        return PANEL_WIDTH + TAB_OUTSIDE_GAP + TAB_WIDTH;
    }

    /** Centers the altar in the space left beside JEI's right-hand list when that overlay is present. */
    public static int leftPos(int screenWidth, boolean jeiLoaded) {
        int visibleWidth = screenWidth - (jeiLoaded ? JEI_RIGHT_INSET : 0);
        return Math.max(0, (visibleWidth - totalWidth()) / 2);
    }

    public static int tabY(Page page) {
        int index = java.util.Arrays.asList(RAIL).indexOf(page);
        return TAB_ROW_Y + (RAIL.length - 1 - index) * (TAB_HEIGHT + TAB_GAP);
    }

    /** One enchanting offer's top edge. */
    public static int offerY(int slot) {
        return CONTENT_TOP + slot * OFFER_HEIGHT;
    }

    /** The enchanting page's lapis well sits at the start of the action line, where the price sits elsewhere. */
    public static int lapisSlotX() {
        return LEFT_MARGIN;
    }

    public static int lapisSlotY() {
        return actionY() - 1;
    }

    public static int tabX(Page page) {
        return PANEL_WIDTH + TAB_OUTSIDE_GAP;
    }

    /** Inset at the chamber's top-right. The worked item stays visible on every page. */
    public static int slotX() {
        return PANEL_WIDTH - LEFT_MARGIN - SLOT;
    }

    public static int slotY() {
        return 25;
    }

    /** One role's row on the room page. */
    public static int roleY(int index) {
        return CONTENT_TOP + index * ROW_HEIGHT;
    }

    /** The rule between the room's figures and the player's own essence. */
    public static int roomRuleY(int roles) {
        return CONTENT_TOP + roles * ROW_HEIGHT + 2 * SEPARATOR_GAP;
    }

    public static int essenceY(int roles) {
        return roomRuleY(roles) + 1 + SEPARATOR_GAP;
    }

    /** One enchantment's row on the extraction page. */
    public static int candidateY(int index) {
        return CONTENT_TOP + index * ROW_HEIGHT;
    }

    /**
     * The price-or-refusal line and the commit button, which share it.
     *
     * <p>The sentence and button share a line near the chamber's lower edge, leaving the inventory unchanged.
     * The sentence is left-aligned and the button is right-aligned.
     */
    public static int actionY() {
        return CONTENT_TOP + MAX_ROWS * ROW_HEIGHT + 11;
    }

    public static int buttonX() {
        return PANEL_WIDTH - LEFT_MARGIN - BUTTON_WIDTH;
    }

    /**
     * How much room the price-or-refusal sentence actually has, in pixels.
     *
     * <p><b>It exists because a line was written that did not fit and nothing checked.</b> The ritual's first
     * version put the price and the odds on one line — <i>"Stakes 60 essence and 320 xp · 72% to succeed · 2%
     * to lock it on for good"</i> — which is well over twice this, so it ran under the commit button and off
     * the panel. The odds moved to the title's line, which is spare on both ritual pages because its usual
     * figure is the batch size and that is always one for a gamble.
     *
     * <p>Kept as arithmetic rather than a comment so {@code AltarLayoutTest} can hold the budget still. The
     * test cannot measure a string — Minecraft's font needs a game — so what it guards is the <i>space</i>:
     * a change that narrows this, by widening the button or the margin, fails there rather than in a client.
     */
    public static int actionTextWidth() {
        return buttonX() - LEFT_MARGIN - SEPARATOR_GAP;
    }

    /** The bottom of the taller page. Fixed, so the inventory does not move when tabs are switched. */
    private static int contentBottom(int roles) {
        return Math.max(essenceY(roles) + ROW_HEIGHT, actionY() + BUTTON_HEIGHT);
    }

    /** Main grid on the right, leaving room for the equipment and live player model on the left. */
    public static int inventoryX() {
        return 138;
    }

    public static int inventoryY(int roles) {
        return contentBottom(roles) + INVENTORY_GAP;
    }

    /** Armour column, ordered helmet to boots, beside the live player model. */
    public static int armourX() {
        return 41;
    }

    public static int armourY(int index, int roles) {
        if (index < 0 || index >= 4) throw new IllegalArgumentException("armour slot index must be 0..3");
        return inventoryY(roles) + 1 + index * SLOT;
    }

    /** Offhand sits at the lower right of the player model, as in vanilla's inventory. */
    public static int offhandX() {
        return 110;
    }

    public static int offhandY(int roles) {
        return inventoryY(roles) + 55;
    }

    public static int playerLeft() {
        return armourX() + SLOT;
    }

    public static int playerRight() {
        return playerLeft() + 50;
    }

    public static int playerTop(int roles) {
        return inventoryY(roles);
    }

    public static int playerBottom(int roles) {
        return playerTop(roles) + 4 * SLOT;
    }

    public static int hotbarY(int roles) {
        return inventoryY(roles) + 3 * SLOT + HOTBAR_GAP;
    }

    /**
     * How tall the whole screen is.
     *
     * <p><b>Takes the number of roles rather than a room</b>, which is the whole of what changed: it is the same
     * answer for every room, because no row is ever taller than any other now. The parameter is there so the
     * roster growing a seventh role is a number the panel already knows how to be tall enough for.
     */
    public static int height(int roles) {
        return inventoryY(roles) + INVENTORY_HEIGHT + BOTTOM_MARGIN;
    }
}
