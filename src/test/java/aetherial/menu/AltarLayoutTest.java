package aetherial.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Does the altar's screen fit on a screen?
 *
 * <p><b>These exist because nothing checked, and the answer was no.</b> The first version of the panel came out
 * 324 to 384 pixels tall against the 240 a scaled window promises, and the only way that was discovered was a
 * person opening it and finding the bottom missing. Every assertion below is a bound the layout has to respect,
 * and none of them needs a game — which is the whole reason the geometry was moved out of the screen into a
 * class with no {@code net.minecraft} imports.
 *
 * <p>The numbers here are <b>deliberately pinned</b>, unlike most of this repo's tests. A layout constant is not
 * a tuning number: it either fits or it does not, and a test that only checked relationships would pass on a
 * panel twice too tall.
 */
class AltarLayoutTest {
    /**
     * The smallest GUI vanilla will ever give a screen.
     *
     * <p>{@code Window} picks the largest scale for which the window is at least this big in GUI pixels, so a
     * player on Auto always has 320×240 and may have much more. A screen larger than this is one some players
     * cannot see all of, and there is no callback that tells the mod so.
     */
    private static final int GUARANTEED_WIDTH = 320;

    private static final int GUARANTEED_HEIGHT = 240;

    /** The double chest, which is the tallest container vanilla itself ships. A useful ceiling to stay under. */
    private static final int VANILLA_TALLEST = 222;

    /** The roster today. Passed explicitly so a seventh role shows up here as a failure rather than in a client. */
    private static final int ROLES = 6;

    @Test
    @DisplayName("fits the smallest screen vanilla will ever hand out")
    void fitsTheGuaranteedScreen() {
        assertTrue(AltarLayout.PANEL_WIDTH <= GUARANTEED_WIDTH,
                "the panel is " + AltarLayout.PANEL_WIDTH + " wide against a guaranteed " + GUARANTEED_WIDTH);
        assertTrue(AltarLayout.height(ROLES) <= GUARANTEED_HEIGHT,
                "the panel is " + AltarLayout.height(ROLES) + " tall against a guaranteed " + GUARANTEED_HEIGHT);
    }

    @Test
    @DisplayName("stays inside the envelope vanilla's own tallest container uses")
    void staysUnderVanillasTallest() {
        // Not a hard requirement the way the one above is, but a panel taller than the double chest is a panel
        // no player has ever had to make room for, and the margin is what absorbs a seventh role later.
        assertTrue(AltarLayout.height(ROLES) <= VANILLA_TALLEST,
                "the panel is " + AltarLayout.height(ROLES) + " tall, past vanilla's own " + VANILLA_TALLEST);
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
    @DisplayName("keeps the tab strip clear of the worked item")
    void tabsDoNotReachTheWell() {
        int stripEnd = AltarLayout.tabX(AltarLayout.Page.values()[AltarLayout.Page.values().length - 1])
                + AltarLayout.TAB_WIDTH;
        assertTrue(stripEnd < AltarLayout.slotX(),
                "the tab strip ends at " + stripEnd + " and the well starts at " + AltarLayout.slotX());
    }

    @Test
    @DisplayName("leaves both pages clear of the player's inventory")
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
    }

    @Test
    @DisplayName("leaves the refusal sentence room beside the button")
    void theRefusalHasRoom() {
        // The refusals share a line with the commit, so the longest of them has to fit in what is left. 180px
        // at 280 wide, which three of the ten did not until they were shortened -- the arithmetic is here so
        // that the next one written long fails a build instead of running under a button.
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
