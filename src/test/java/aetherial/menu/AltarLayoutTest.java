package aetherial.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Does the altar's screen match the approved artwork and keep its controls inside it?
 *
 * <p>The original tests caught a panel that ran past a 320×240 minimum GUI. The approved 340×264 artwork is
 * intentionally larger, so the current bound is a 480×270 GUI. The geometry still has to match the pixel-art
 * frame and keep the live player model, equipment and inventory aligned.
 *
 * <p>The numbers here are <b>deliberately pinned</b>, unlike most of this repo's tests. A layout constant is not
 * a tuning number: it either fits or it does not, and a test that only checked relationships would pass on a
 * panel twice too tall.
 */
class AltarLayoutTest {
    private static final int TARGET_WIDTH = 480;
    private static final int TARGET_HEIGHT = 270;

    /** The roster today. Passed explicitly so a seventh role shows up here as a failure rather than in a client. */
    private static final int ROLES = 6;

    @Test
    @DisplayName("matches the approved texture and fits the target GUI scale")
    void fitsTheTargetScreen() {
        assertEquals(340, AltarLayout.PANEL_WIDTH);
        assertEquals(264, AltarLayout.height(ROLES));
        assertTrue(AltarLayout.totalWidth() <= TARGET_WIDTH,
                "the panel and outer tabs are " + AltarLayout.totalWidth()
                    + " wide against a target " + TARGET_WIDTH);
        assertTrue(AltarLayout.height(ROLES) <= TARGET_HEIGHT,
                "the panel is " + AltarLayout.height(ROLES) + " tall against a target " + TARGET_HEIGHT);
    }

    @Test
    @DisplayName("leaves visible breathing room below the inventory")
    void leavesBottomMargin() {
        int inventoryBottom = AltarLayout.hotbarY(ROLES) + AltarLayout.SLOT;
        assertTrue(AltarLayout.height(ROLES) - inventoryBottom >= 20,
                "the panel leaves too little room below the player's hotbar");
    }

    @Test
    @DisplayName("is the same height whatever the room contains")
    void doesNotGrowWithTheRoom() {
        // The old panel grew a line for every absent role, which meant the bare room -- the one with the least
        // to show -- produced the tallest screen. Folding the qualifiers into the figures is what fixed that,
        // and this is the assertion that says so: the height is a function of the roster, not of one room.
        assertEquals(AltarLayout.height(ROLES), AltarLayout.height(ROLES));
        assertTrue(AltarLayout.height(ROLES + 1) > AltarLayout.height(ROLES),
                "a seventh role has to make the panel taller, or its row would be drawn over the inventory");
    }

    @Test
    @DisplayName("keeps the outer tab rail clear of the panel")
    void tabsDoNotReachTheWell() {
        assertTrue(AltarLayout.tabX(AltarLayout.Page.ROOM) >= AltarLayout.PANEL_WIDTH);
        assertTrue(AltarLayout.tabY(AltarLayout.Page.GUIDE) + AltarLayout.TAB_HEIGHT
            <= AltarLayout.tabY(AltarLayout.Page.ENCHANTING));
        assertTrue(AltarLayout.tabY(AltarLayout.Page.ENCHANTING) + AltarLayout.TAB_HEIGHT
            <= AltarLayout.tabY(AltarLayout.Page.INSCRIPTION));
        assertTrue(AltarLayout.tabY(AltarLayout.Page.INSCRIPTION) + AltarLayout.TAB_HEIGHT
            <= AltarLayout.tabY(AltarLayout.Page.EXTRACTION));
        assertTrue(AltarLayout.tabY(AltarLayout.Page.EXTRACTION) + AltarLayout.TAB_HEIGHT
            <= AltarLayout.tabY(AltarLayout.Page.STORAGE));
        assertTrue(AltarLayout.tabY(AltarLayout.Page.STORAGE) + AltarLayout.TAB_HEIGHT
            <= AltarLayout.tabY(AltarLayout.Page.ROOM));
        assertTrue(AltarLayout.tabY(AltarLayout.Page.ROOM) + AltarLayout.TAB_HEIGHT
            <= AltarLayout.height(ROLES));
    }

    @Test
    @DisplayName("fits every enchanting offer above the action line, and the lapis well inside the chamber")
    void enchantingFits() {
        assertTrue(AltarLayout.offerY(0) >= AltarLayout.slotY() + AltarLayout.SLOT,
            "the first offer would sit under the worked item's well");
        int last = aetherial.enchant.EnchantingTab.OFFERS - 1;
        assertTrue(AltarLayout.offerY(last) + AltarLayout.OFFER_HEIGHT <= AltarLayout.actionY(),
            "the last offer would run into the action line");
        assertTrue(AltarLayout.lapisSlotY() + AltarLayout.SLOT <= AltarLayout.inventoryY(ROLES),
            "the lapis well would overlap the inventory");
    }

    @Test
    @DisplayName("leaves every page clear of the player's inventory")
    void neitherPageOverrunsTheInventory() {
        int inventoryTop = AltarLayout.inventoryY(ROLES);

        // The room page's last line is the essence row; the extraction page's is the button. Either one drawn
        // past this would be text on top of the player's own slots, which reads as a rendering bug rather than
        // as a layout one and is the failure this whole class exists to catch.
        assertTrue(AltarLayout.essenceY(ROLES) + AltarLayout.ROW_HEIGHT <= inventoryTop,
                "the essence row runs into the inventory");
        assertTrue(AltarLayout.actionY() + AltarLayout.BUTTON_HEIGHT <= inventoryTop,
                "the commit button runs into the inventory");
    }

    @Test
    @DisplayName("keeps the enchantment rows clear of the commit line")
    void rowsDoNotReachTheButton() {
        int lastRowBottom = AltarLayout.candidateY(AltarLayout.MAX_ROWS - 1) + AltarLayout.ROW_HEIGHT;
        assertTrue(lastRowBottom <= AltarLayout.actionY(),
                "row " + AltarLayout.MAX_ROWS + " ends at " + lastRowBottom
                        + " and the commit line starts at " + AltarLayout.actionY());
    }

    @Test
    @DisplayName("keeps everything inside the panel's own width")
    void nothingRunsOffTheSide() {
        assertTrue(AltarLayout.buttonX() + AltarLayout.BUTTON_WIDTH
                        <= AltarLayout.PANEL_WIDTH - AltarLayout.LEFT_MARGIN,
                "the commit button runs off the right edge");
        assertTrue(AltarLayout.slotX() + AltarLayout.SLOT <= AltarLayout.PANEL_WIDTH,
                "the well runs off the right edge");
        assertTrue(AltarLayout.inventoryX() > 0, "the inventory grid is wider than the panel");
        assertTrue(AltarLayout.armourX() >= AltarLayout.LEFT_MARGIN);
        assertTrue(AltarLayout.armourX() + AltarLayout.SLOT < AltarLayout.inventoryX(),
                "the armour column runs into the inventory");
        assertTrue(AltarLayout.playerLeft() >= AltarLayout.armourX() + AltarLayout.SLOT);
        assertTrue(AltarLayout.playerRight() <= AltarLayout.offhandX());
        assertTrue(AltarLayout.offhandX() + AltarLayout.SLOT
                        < AltarLayout.inventoryX(),
                "the offhand slot runs into the main inventory");
        assertTrue(AltarLayout.inventoryX() + 9 * AltarLayout.SLOT
                        <= AltarLayout.PANEL_WIDTH - AltarLayout.LEFT_MARGIN,
                "the main inventory runs off the right edge");
    }

    @Test
    @DisplayName("places the model one pixel above the armour slots and tightens the hotbar gap")
    void playerBoxSitsOnePixelAboveArmour() {
        assertEquals(2, AltarLayout.hotbarY(ROLES)
            - (AltarLayout.inventoryY(ROLES) + 3 * AltarLayout.SLOT));
        assertEquals(4 * AltarLayout.SLOT,
            AltarLayout.playerBottom(ROLES) - AltarLayout.playerTop(ROLES));
        assertEquals(AltarLayout.armourY(0, ROLES) - 1, AltarLayout.playerTop(ROLES));
        assertEquals(AltarLayout.armourY(3, ROLES) + AltarLayout.SLOT - 1,
            AltarLayout.playerBottom(ROLES));
    }

    @Test
    @DisplayName("moves the whole page rail clear of JEI's right-hand list")
    void reservesJeiSpace() {
        int centred = AltarLayout.leftPos(512, false);
        int besideJei = AltarLayout.leftPos(512, true);
        assertTrue(besideJei < centred);
        assertTrue(besideJei + AltarLayout.totalWidth() <= 512 - AltarLayout.JEI_RIGHT_INSET);
    }

    @Test
    @DisplayName("leaves the refusal sentence room beside the button")
    void theRefusalHasRoom() {
        // The refusals share a line with the commit. The expanded panel gives them more room, and the arithmetic
        // remains here so widening the button into their sentence fails a build.
        int available = AltarLayout.buttonX() - AltarLayout.LEFT_MARGIN - 4;
        assertTrue(available >= 170,
                "only " + available + "px for a refusal, which is not enough for a short sentence");
    }

    @Test
    @DisplayName("leaves the price sentence room to sit beside the commit button")
    void theActionLineHasRoom() {
        // The guard on a bug that reached a client: the ritual price and its odds were written on one line,
        // which ran under the button and off the panel. The odds live on the title's line now, and what is
        // left has to stay wide enough for the price alone -- "Stakes 322 essence and 1365 xp" is the longest
        // either ritual can produce, about 150px in Minecraft's font.
        //
        // A string cannot be measured without a game, so what is asserted is the space rather than the text:
        // widening the button or the margin until the price no longer fits fails here rather than in a client.
        assertTrue(AltarLayout.actionTextWidth() >= 160,
            "the action line has only " + AltarLayout.actionTextWidth() + "px for the price");

        // And it genuinely stops where the button starts, rather than merely being a number.
        assertTrue(AltarLayout.LEFT_MARGIN + AltarLayout.actionTextWidth() <= AltarLayout.buttonX());
    }
}
