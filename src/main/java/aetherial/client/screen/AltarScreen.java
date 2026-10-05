package aetherial.client.screen;

import java.util.List;
import java.util.Locale;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.client.renderer.RenderPipelines;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import aetherial.AeColours;
import aetherial.AeConfig;
import aetherial.curse.AeCurseLock;
import aetherial.curse.AeCurseRemoval;
import aetherial.curse.CurseFate;
import aetherial.curse.CurseRemoval;
import aetherial.curse.CurseVerdict;
import aetherial.essence.AeEssence;
import aetherial.essence.EssenceLevels;
import aetherial.enchant.AeCeilings;
import aetherial.enchant.EnchantingTab;
import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeInscription;
import aetherial.enchant.AeItemEnchantments;
import aetherial.enchant.AeSealStrip;
import aetherial.enchant.AeWidenings;
import aetherial.enchant.InscriptionCost;
import aetherial.AetherialEnchanting;
import aetherial.registry.AeItems;

import aetherial.extract.AeExtraction;
import aetherial.extract.AeOverCapExtraction;
import aetherial.extract.AePurse;
import aetherial.extract.ExperiencePoints;
import aetherial.extract.ExtractionCost;
import aetherial.extract.ExtractionVerdict;
import aetherial.extract.OverCapVerdict;
import aetherial.library.AeLibrary;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.menu.AltarLayout;
import aetherial.menu.AltarMenu;
import aetherial.ritual.RitualRisk;
import aetherial.repair.AeAltarRepair;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * The altar's screen: room, book storage, extraction, inscription and a reference guide.
 *
 * <p><b>Tabbed pages because the room and rituals do not fit together in 240 pixels.</b> {@link AltarLayout} carries that
 * arithmetic, and the first version of this screen was half again too tall for any scaled window. The tab strip
 * is also the shape the later rituals need —
 * so it is built once here rather than retrofitted around each of them.
 *
 * <p>Section 2 calls the structure panel mandatory rather than a nicety, and gives the reason. Free placement
 * has no "pattern complete" moment, and dimming is invisible — a player who walls a Brazier in has no way to
 * discover that it now counts for a fraction, and would reasonably conclude the mod was broken rather than that
 * their architecture had a price. <b>The dimmed figure is the line that panel exists for</b>; the counts are
 * only what makes it legible.
 *
 * <p><b>Each role is one line now, with its qualifier folded into the figure.</b> It used to carry a second
 * line — the layout §2 was designed around — and that cost 10 pixels per role, which is what put the panel past
 * the ceiling. Every word survived the move: an absent role's figure <i>is</i> what it would unlock, since the
 * qualifier already says the count is zero, and a Brazier's reach and a Shelf's contents follow their counts
 * after a separator.
 *
 * <p>The carved stone and violet frame is a pixel-art texture, with live glyphs, text and offerings drawn over it.
 *
 * <p><b>Retained mode.</b> Nothing here draws immediately: {@code extractBackground} and {@code extractLabels}
 * submit through a {@link GuiGraphicsExtractor} and the game draws later. {@code extractLabels} runs inside a
 * pose already translated by {@code leftPos}/{@code topPos}, so its coordinates are panel-relative while
 * {@code extractBackground}'s are absolute — §8 and §13 of the workspace API notes carry the whole of this.
 *
 * <h2>The extraction page</h2>
 *
 * <p>One row per enchantment on the item in the well, a price, and a commit. <b>Ticking is client-side and the
 * whole selection travels on the click</b> — see {@code AltarMenu}, which owns that decision and the bitmask
 * that carries it. Nothing here is authoritative: the verdict drawn beside the button is built from the same
 * inputs the server uses, through {@code AeExtraction.choiceOf} and {@code priceOf}, so that the sentence a
 * player reads is the one the server will act on — but the server reaches its own and the button is only ever a
 * request.
 */
public class AltarScreen extends AbstractContainerScreen<AltarMenu> {
    /** Vanilla's own container palette, so an untextured panel still reads as a Minecraft screen. */
    private static final int PANEL_FILL = 0xFF171326;
    private static final int PANEL_LIGHT = 0xFF9B78B9;
    private static final int PANEL_DARK = 0xFF382A50;

    /** A slot well is the panel's bevel turned inside out: dark on top and left, light on bottom and right. */
    private static final int WELL_FILL = 0xFF100D20;

    private static final int TEXT = 0xFFE9DDF7;
    private static final int TEXT_ABSENT = 0xFF988BA9;

    /** Vanilla's own inset-groove pair, which is what a divider inside a container panel is made of. */
    private static final int SEPARATOR_DARK = 0xFF674780;
    private static final int SEPARATOR_LIGHT = 0xFF382A50;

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

    /** Leave space between a highlighted row's edge and its rhombus. */
    private static final int CANDIDATE_INSET = 2;

    /** Where an enchantment row starts. Full width now that the well has moved up beside the tabs. */
    private static final int CANDIDATE_X = AltarLayout.LEFT_MARGIN;

    /** Six, and asked once rather than counted at four call sites. */
    private static final int ROLES = ComponentRole.values().length;

    /**
     * The player whose bank the essence line shows.
     *
     * <p>Taken from the inventory handed to the constructor rather than from {@code Minecraft.getInstance()}:
     * this is the same player the menu was opened for by construction, where the singleton is only the same
     * player in practice.
     */
    private final Player player;

    /**
     * Which page is showing. Applied locally first for an immediate tab change, then saved on the altar by the
     * menu button packet so this particular altar reopens where its last visitor left it.
     */
    private AltarLayout.Page page;

    /**
     * Which rows are ticked, one bit per candidate.
     *
     * <p>Client-side and transient by design — see {@code AltarMenu}. It is cleared whenever the item in the
     * well changes, because a bit index means "the nth enchantment on the item in the slot" and that sentence
     * stops being true the moment the slot does.
     */
    private int selection;

    /** What was in the well last tick, so {@link #selection} can notice the item changing under it. */
    private ItemStack lastSeen = ItemStack.EMPTY;

    /**
     * What should happen to a ticked curse.
     *
     * <p>Section 6 makes this a choice taken before the ritual runs, and the user settled that it is
     * <b>three-way</b> — file it, mint it onto a book, or destroy it. {@link CurseFate#TO_LIBRARY} is where the
     * cycle starts because it is the tidiest of the two conserving fates and costs the player no inventory
     * slot; {@link CurseFate#DESTROYED} is last because the mod's rule is conservation unless someone says
     * otherwise. Reset whenever the selection is cleared, so a row turned back on never arrives already set to
     * destroy.
     */
    private CurseFate curseFate = CurseFate.TO_LIBRARY;

    private @Nullable Button commit;
    private @Nullable Button inscriptionCommit;
    private @Nullable Button prepareOfferings;
    private @Nullable Button sourceButton;
    private @Nullable Button minusButton;
    private @Nullable Button plusButton;
    private @Nullable Button guidePrevious;
    private @Nullable Button guideNext;
    private @Nullable Button guideCatalogue;
    private @Nullable Button rerollButton;
    private @Nullable Button repairPoolButton;
    private @Nullable Button repairCommit;
    private AeAltarRepair.Pool repairPool = AeAltarRepair.Pool.ITEM;
    private @Nullable EditBox searchBox;
    private String inscriptionQuery = "";
    private int inscriptionScroll;
    private int artifactIndex;
    private int artifactScroll;
    private @Nullable Button artifactCommit;
    private int storageScroll;
    private int guideChapter;
    private int guideScroll;
    private int inscriptionIndex = -1;
    private int inscriptionLevel = 1;
    private AeInscription.Source inscriptionSource = AeInscription.Source.CRAFT;
    private boolean suppressPageTooltip;
    private boolean pointerDown;

    /**
     * <b>26.2 note:</b> {@code imageWidth} and {@code imageHeight} are {@code final} and are set through the
     * five-argument constructor. Every 1.21-era guide assigns them in the body, which no longer compiles.
     *
     * <p>The height comes from {@link AltarLayout} and <b>no longer depends on the room</b>. It used to grow a
     * line for every absent role, which meant a player in a bare room got the tallest possible screen at the
     * exact moment they had the least to look at — and, at six absent roles, one that did not fit at all.
     */
    public AltarScreen(AltarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, AltarLayout.PANEL_WIDTH, AltarLayout.height(ROLES));
        this.player = inventory.player;
        this.page = menu.openingViewState().page();
        this.inscriptionLevel = menu.openingViewState().level();
        this.inscriptionSource = menu.openingViewState().source();
        String savedEnchantment = menu.openingViewState().enchantmentId();
        for (int index = 0; index < menu.inscriptionCatalog().size(); index++) {
            String id = menu.inscriptionCatalog().get(index).unwrapKey().orElseThrow().identifier().toString();
            if (id.equals(savedEnchantment)) {
                this.inscriptionIndex = index;
                break;
            }
        }
    }

    /** Keep the inscription list and detail column in the same proportions inside the wider altar chamber. */
    private static int inscriptionX(int oldX) {
        return AltarLayout.LEFT_MARGIN + Math.round((oldX - 11) * 284.0F / 256.0F);
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = AltarLayout.leftPos(this.width, ModList.get().isLoaded("jei"));

        for (AltarLayout.Page tab : AltarLayout.Page.values()) {
            this.addRenderableWidget(new ArcaneTabButton(this.leftPos + AltarLayout.tabX(tab),
                this.topPos + AltarLayout.tabY(tab),
                Component.translatable("gui.aetherial.altar.tab." + tab.name().toLowerCase(Locale.ROOT)),
                tab == AltarLayout.Page.GUIDE
                    ? Identifier.withDefaultNamespace("textures/item/book.png")
                    : tab == AltarLayout.Page.REPAIR
                    ? Identifier.withDefaultNamespace("textures/item/iron_ingot.png")
                    : tab == AltarLayout.Page.ARTIFACTS
                    ? AetherialEnchanting.id("textures/item/essence_vessel.png")
                    : AetherialEnchanting.id("textures/gui/tab_" + tab.name().toLowerCase(Locale.ROOT) + ".png"),
                button -> this.show(tab), () -> this.page == tab, () -> this.suppressPageTooltip));
        }

        this.commit = new ArcaneButton(this.leftPos + AltarLayout.buttonX(),
            this.topPos + AltarLayout.actionY(), AltarLayout.BUTTON_WIDTH, AltarLayout.BUTTON_HEIGHT,
            Component.translatable("gui.aetherial.altar.extract"), button -> this.commit(), () -> false);
        this.addRenderableWidget(this.commit);

        this.searchBox = this.addRenderableWidget(new EditBox(this.font, this.leftPos + inscriptionX(13),
            this.topPos + 47, inscriptionX(166) - inscriptionX(13), 12,
            Component.translatable("gui.aetherial.altar.inscription.search")));
        this.searchBox.setBordered(false);
        this.searchBox.setTextColor(TEXT);
        this.searchBox.setHint(Component.translatable("gui.aetherial.altar.inscription.search"));
        this.searchBox.setMaxLength(120);
        this.searchBox.setValue(this.inscriptionQuery);
        this.searchBox.setResponder(value -> {
            this.inscriptionQuery = value;
            this.inscriptionScroll = 0;
        });

        this.sourceButton = this.addRenderableWidget(new ArcaneButton(this.leftPos + inscriptionX(181),
            this.topPos + 45, inscriptionX(267) - inscriptionX(181), 14, Component.empty(), button -> {
                this.inscriptionSource = this.inscriptionSource == AeInscription.Source.CRAFT
                    ? AeInscription.Source.LIBRARY : AeInscription.Source.CRAFT;
                this.saveInscriptionView();
                this.refreshCommit();
            }, () -> false));
        this.minusButton = this.addRenderableWidget(new ArcaneButton(this.leftPos + inscriptionX(181),
            this.topPos + 72, inscriptionX(197) - inscriptionX(181), 13, Component.literal("−"),
            button -> this.changeInscriptionLevel(-1),
            () -> false));
        this.plusButton = this.addRenderableWidget(new ArcaneButton(this.leftPos + inscriptionX(251),
            this.topPos + 72, inscriptionX(267) - inscriptionX(251), 13, Component.literal("+"),
            button -> this.changeInscriptionLevel(1),
            () -> false));
        this.inscriptionCommit = this.addRenderableWidget(new ArcaneButton(
            this.leftPos + AltarLayout.buttonX(), this.topPos + AltarLayout.actionY(),
            AltarLayout.BUTTON_WIDTH, AltarLayout.BUTTON_HEIGHT,
            Component.translatable("gui.aetherial.altar.inscription.commit"), button -> this.commitInscription(),
            () -> false));
        this.prepareOfferings = this.addRenderableWidget(new ArcaneButton(
            this.leftPos + inscriptionX(13), this.topPos + 113,
            inscriptionX(166) - inscriptionX(13), 14,
            Component.translatable("gui.aetherial.altar.inscription.prepare"),
            button -> this.prepareOfferings(), () -> false));
        this.artifactCommit = this.addRenderableWidget(new ArcaneButton(
            this.leftPos + AltarLayout.buttonX(), this.topPos + AltarLayout.actionY(),
            AltarLayout.BUTTON_WIDTH, AltarLayout.BUTTON_HEIGHT,
            Component.translatable("gui.aetherial.artifact.craft"), button -> {
                if (this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(
                    this.menu.containerId, AltarMenu.ARTIFACT_FLAG | this.artifactIndex);
            }, () -> false));
        this.rerollButton = this.addRenderableWidget(new ArcaneButton(
            this.leftPos + AltarLayout.buttonX(), this.topPos + AltarLayout.actionY(),
            AltarLayout.BUTTON_WIDTH, AltarLayout.BUTTON_HEIGHT,
            Component.translatable("gui.aetherial.altar.enchanting.reroll", EnchantingTab.REROLL_LAPIS),
            button -> this.sendEnchanting(AltarMenu.REROLL), () -> false));
        this.repairPoolButton = this.addRenderableWidget(new ArcaneButton(
            this.leftPos + AltarLayout.LEFT_MARGIN, this.topPos + 48, 116, 16,
            Component.empty(), button -> {
                this.repairPool = this.repairPool == AeAltarRepair.Pool.ITEM
                    ? AeAltarRepair.Pool.WINGS : AeAltarRepair.Pool.ITEM;
                this.refreshCommit();
            }, () -> false));
        this.repairCommit = this.addRenderableWidget(new ArcaneButton(
            this.leftPos + AltarLayout.buttonX(), this.topPos + AltarLayout.actionY(),
            AltarLayout.BUTTON_WIDTH, AltarLayout.BUTTON_HEIGHT,
            Component.translatable("gui.aetherial.altar.repair.commit"), button -> {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                        AltarMenu.repairButtonId(this.repairPool));
                }
            }, () -> false));
        this.guidePrevious = this.addRenderableWidget(new ArcaneButton(
            this.leftPos + AltarLayout.LEFT_MARGIN, this.topPos + 146, 24, 15,
            Component.literal("<"), button -> this.turnGuide(-1), () -> false));
        this.guideNext = this.addRenderableWidget(new ArcaneButton(
            this.leftPos + AltarLayout.LEFT_MARGIN + 28, this.topPos + 146, 24, 15,
            Component.literal(">"), button -> this.turnGuide(1), () -> false));
        this.guideCatalogue = this.addRenderableWidget(new ArcaneButton(
            this.leftPos + AltarLayout.buttonX(), this.topPos + 146,
            AltarLayout.BUTTON_WIDTH, 15, GuideContent.label("catalogue"),
            button -> this.minecraft.gui.pushScreenLayer(new EnchantmentLookupScreen(ItemStack.EMPTY)),
            () -> false));
        this.refreshCommit();
    }

    private void turnGuide(int direction) {
        this.guideChapter = Math.floorMod(this.guideChapter + direction, GuideContent.count());
        this.guideScroll = 0;
    }

    private void show(AltarLayout.Page tab) {
        this.page = tab;
        this.menu.setPage(tab);
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                AltarMenu.pageStateButtonId(tab));
        }
        this.suppressPageTooltip = true;
        this.refreshCommit();
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (this.suppressPageTooltip && !this.pointerDown && !this.overPageRail(mouseX, mouseY)) {
            this.suppressPageTooltip = false;
        }
        super.mouseMoved(mouseX, mouseY);
    }

    private boolean overPageRail(double mouseX, double mouseY) {
        int x = this.leftPos + AltarLayout.tabX(AltarLayout.Page.ROOM) - 4;
        int top = this.topPos + AltarLayout.tabY(AltarLayout.Page.GUIDE) - 4;
        int bottom = this.topPos + AltarLayout.tabY(AltarLayout.Page.ROOM) + AltarLayout.TAB_HEIGHT + 4;
        return mouseX >= x && mouseX < x + AltarLayout.TAB_WIDTH + 8 && mouseY >= top && mouseY < bottom;
    }

    private @Nullable Holder<Enchantment> selectedInscription() {
        List<Holder<Enchantment>> catalog = this.menu.inscriptionCatalog();
        return this.inscriptionIndex >= 0 && this.inscriptionIndex < catalog.size()
            ? catalog.get(this.inscriptionIndex) : null;
    }

    private List<Holder<Enchantment>> matchingInscriptions() {
        List<Holder<Enchantment>> matches = new ArrayList<>();
        ItemStack target = this.menu.input();
        boolean anyItem = target.isEmpty();
        boolean book = target.is(Items.BOOK) || target.is(Items.ENCHANTED_BOOK);
        boolean rune = aetherial.rune.AeRunes.isRune(target);
        var registries = this.player.level().registryAccess();
        for (Holder<Enchantment> holder : this.menu.inscriptionCatalog()) {
            boolean runePower = aetherial.enchant.AeEnchantmentProfile.isRune(holder);
            if (!anyItem && rune != runePower) continue;
            if (!anyItem && !book && !rune && (!AeItemEnchantments.canHold(target)
                    || !AeWidenings.canPlace(registries, holder, target))) {
                continue;
            }
            String id = holder.unwrapKey().orElseThrow().identifier().toString();
            if (LookupSearch.matches(this.inscriptionQuery, holder.value().description().getString(), id)) {
                matches.add(holder);
            }
        }
        return matches;
    }

    private void changeInscriptionLevel(int step) {
        Holder<Enchantment> selected = this.selectedInscription();
        if (selected == null) return;
        int ceiling = AeCeilings.ceilingFor(this.player.level().registryAccess(), selected);
        this.inscriptionLevel = Math.clamp(this.inscriptionLevel + step, 1, Math.min(255, ceiling));
        this.saveInscriptionView();
        this.refreshCommit();
    }

    private void saveInscriptionView() {
        if (this.inscriptionIndex >= 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                AltarMenu.inscriptionStateButtonId(this.inscriptionIndex, this.inscriptionLevel,
                    this.inscriptionSource));
        }
    }

    private void commitInscription() {
        if (this.selectedInscription() != null && this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                AltarMenu.inscriptionButtonId(this.inscriptionIndex, this.inscriptionLevel, this.inscriptionSource));
        }
    }

    private void prepareOfferings() {
        if (this.selectedInscription() != null && this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                AltarMenu.prepareOfferingsButtonId(this.inscriptionIndex, this.inscriptionLevel));
        }
    }

    /**
     * Keeps the tick boxes and the button honest between ticks.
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
        this.refreshCommit();
    }

    /**
     * The commit button is hidden on the room page rather than merely greyed.
     *
     * <p>A disabled button is a promise that something could enable it, and nothing on the room page can. The
     * worked item stays visible across both pages because it is the altar's subject; the commit does not,
     * because it belongs to one ritual.
     */
    /**
     * <p>The label changes with the selection, and that is section 5's warning rather than a flourish. An
     * over-cap row selects a different operation — several times the price, and a real chance of losing it —
     * so the button has to stop saying "Extract" before the player presses it. The price line beside it changes
     * at the same moment and states the odds.
     */
    private void refreshCommit() {
        if (this.commit != null) {
            this.commit.visible = this.page == AltarLayout.Page.EXTRACTION;
            this.commit.active = this.commit.visible && this.allowed();
            this.commit.setMessage(Component.translatable(
                this.isOwedFiling() ? "gui.aetherial.altar.file_owed"
                    : this.isPurge() ? "gui.aetherial.altar.purge"
                    : this.isRitual() ? "gui.aetherial.altar.ritual"
                    : "gui.aetherial.altar.extract"));
        }
        boolean inscription = this.page == AltarLayout.Page.INSCRIPTION;
        if (this.artifactCommit != null) {
            this.artifactCommit.visible = this.page == AltarLayout.Page.ARTIFACTS;
            this.artifactCommit.active = this.menu.input().isEmpty() && this.menu.room().has(ComponentRole.PEDESTAL);
        }
        if (this.searchBox != null) {
            this.searchBox.visible = inscription;
            this.searchBox.active = inscription;
        }
        if (this.sourceButton != null) {
            this.sourceButton.visible = inscription;
            this.sourceButton.setMessage(Component.translatable("gui.aetherial.altar.inscription.source."
                + this.inscriptionSource.name().toLowerCase(Locale.ROOT)));
        }
        Holder<Enchantment> selected = this.selectedInscription();
        if (this.minusButton != null) {
            this.minusButton.visible = inscription;
            this.minusButton.active = selected != null && this.inscriptionLevel > 1;
        }
        if (this.plusButton != null) {
            this.plusButton.visible = inscription;
            this.plusButton.active = selected != null && this.inscriptionLevel < 255
                && this.inscriptionLevel < AeCeilings.ceilingFor(this.player.level().registryAccess(), selected);
        }
        if (this.inscriptionCommit != null) {
            this.inscriptionCommit.visible = inscription;
            this.inscriptionCommit.active = selected != null
                && this.menu.inscriptionVerdict(selected, this.inscriptionLevel,
                    this.inscriptionSource, this.player).allowed();
        }
        if (this.prepareOfferings != null) {
            this.prepareOfferings.visible = inscription && selected != null
                && this.inscriptionSource == AeInscription.Source.CRAFT;
            this.prepareOfferings.active = selected != null && !this.menu.input().isEmpty();
        }
        if (this.rerollButton != null) {
            this.rerollButton.visible = this.page == AltarLayout.Page.ENCHANTING;
            this.rerollButton.active = this.rerollButton.visible
                && (this.player.hasInfiniteMaterials() || this.menu.lapisAvailable() >= EnchantingTab.REROLL_LAPIS);
        }
        boolean repair = this.page == AltarLayout.Page.REPAIR;
        if (this.repairPoolButton != null) {
            this.repairPoolButton.visible = repair;
            this.repairPoolButton.setMessage(Component.translatable("gui.aetherial.altar.repair.pool."
                + this.repairPool.name().toLowerCase(Locale.ROOT)));
        }
        if (this.repairCommit != null) {
            this.repairCommit.visible = repair;
            this.repairCommit.active = repair && this.menu.repairQuote(this.repairPool, this.player).allowed();
        }
        boolean guide = this.page == AltarLayout.Page.GUIDE;
        if (this.guidePrevious != null) this.guidePrevious.visible = guide;
        if (this.guideNext != null) this.guideNext.visible = guide;
        if (this.guideCatalogue != null) this.guideCatalogue.visible = guide;
    }

    /**
     * Whether the ticked rows describe section 5's over-cap ritual rather than an ordinary extraction.
     *
     * <p>Derived from the selection and never stored, so it cannot disagree with what the player is looking at.
     * {@code AltarMenu} derives the same fact the same way on the server, from its own candidate list.
     */
    private boolean isRitual() {
        return this.menu.chosen(this.selection).stream().anyMatch(AeExtraction.Candidate::overCap);
    }

    /**
     * Whether the one ticked row is Mending a seal still owes the library — the free removal {@code AeSealStrip}
     * describes, and a fourth operation rather than a cheap ordinary pull: it goes to a shelf, not onto a book.
     */
    private boolean isOwedFiling() {
        List<AeExtraction.Candidate> chosen = this.menu.chosen(this.selection);
        return chosen.size() == 1 && AeSealStrip.isOwed(this.menu.input(), chosen.getFirst().enchantment());
    }

    /** Whether the room's shelves have space for one more book, as of opening. */
    private boolean libraryHasRoom() {
        return this.libraryRoom() > 0;
    }

    private int libraryRoom() {
        int capacity = this.menu.room().capacity(ComponentRole.SHELF, Library.BOOKS_PER_SHELF);
        return Math.max(0, capacity - this.menu.librarySize());
    }

    /** The free removal's verdict, from the same inputs the server reads. */
    private aetherial.enchant.MendingFiling owedVerdict() {
        return aetherial.enchant.MendingFiling.removal(this.isOwedFiling(),
            AeExtraction.allowance(this.menu.room()), this.player.hasInfiniteMaterials() ? 1 : this.menu.blankBooks(),
            this.libraryRoom());
    }

    /** Whether the ticked rows describe section 6's forced curse removal. */
    private boolean isPurge() {
        return this.menu.chosen(this.selection).stream().anyMatch(AeExtraction.Candidate::curse);
    }

    /** Whether whichever of the three operations the selection describes would go through. */
    private boolean allowed() {
        if (this.isOwedFiling()) {
            return this.owedVerdict().files();
        }
        if (this.isPurge()) {
            return this.curseVerdict().allowed();
        }
        return this.isRitual() ? this.ritualVerdict().allowed() : this.verdict().allowed();
    }

    /**
     * Steps a cursed row through its four states: untouched, to the shelves, to a book, destroyed.
     *
     * <p><b>A cycle rather than a row of buttons</b>, and the reason is space rather than taste: the action
     * line already has to carry a price, the odds and section 6's lock warning, and the row itself is the only
     * place left that is about this one curse. The row names the state it is in, so the choice is never hidden.
     *
     * <p>Clearing the rest of the selection first is what keeps the panel describing one operation — a curse
     * cannot ride with an ordinary pull or with the over-cap ritual, and the server refuses a selection that
     * tries. Rolling off the end resets to {@link CurseFate#TO_LIBRARY}, so a row turned back on never silently
     * arrives already set to destroy.
     */
    private void cycleCurse(int index) {
        boolean wasOn = (this.selection & (1 << index)) != 0;
        if (!wasOn) {
            this.selection = 1 << index;
            this.curseFate = CurseFate.TO_LIBRARY;
            this.refreshCommit();
            return;
        }

        this.curseFate = switch (this.curseFate) {
            case TO_LIBRARY -> CurseFate.TO_BOOK;
            case TO_BOOK -> CurseFate.DESTROYED;
            case DESTROYED -> CurseFate.TO_LIBRARY;
        };
        if (this.curseFate == CurseFate.TO_LIBRARY) {
            this.selection = 0;
        }
        this.refreshCommit();
    }

    /**
     * Section 6's decision, drawn on the same terms as the other two.
     *
     * <p>The locked-curse check reads the stack in the well, which is synced, so the client can state the one
     * refusal no amount of building will ever change without asking the server about it.
     */
    private CurseVerdict curseVerdict() {
        List<AeExtraction.Candidate> chosen = this.menu.chosen(this.selection);
        RoomSurvey room = this.menu.room();
        int capacity = room.capacity(ComponentRole.SHELF, Library.BOOKS_PER_SHELF);

        return CurseVerdict.decide(
            !this.menu.input().isEmpty(),
            AeCurseRemoval.choiceOf(this.menu.input(), this.menu.candidates(), chosen),
            this.curseFate,
            room.steps(ComponentRole.WARDING_OBELISK),
            Math.max(0, capacity - this.menu.librarySize()),
            this.player.hasInfiniteMaterials() ? chosen.size() : this.menu.blankBooks(),
            AeCurseRemoval.priceOf(AePurse.readingAltar(this.player), chosen));
    }

    /**
     * The same decision the server will make, from the same inputs.
     *
     * <p>Drawn rather than acted on. The client has everything it needs — the stack is in a synced slot, the
     * room and the library's used count came through the open buffer, and essence and experience are synced
     * player state — so it can say the sentence without asking. What it must never do is <i>believe</i> it:
     * {@code AeExtraction.perform} runs the whole check again against the real world before it moves anything.
     */
    private ExtractionVerdict verdict() {
        List<AeExtraction.Candidate> chosen = this.menu.chosen(this.selection);
        RoomSurvey room = this.menu.room();

        return ExtractionVerdict.decide(
            !this.menu.input().isEmpty(),
            AeExtraction.choiceOf(this.menu.candidates(), chosen),
            AeExtraction.allowance(room),
            this.player.hasInfiniteMaterials() ? chosen.size() : this.menu.blankCarriers(chosen),
            AeExtraction.priceOf(AePurse.readingAltar(this.player), chosen));
    }

    /**
     * The same decision again, for section 5's ritual — and drawn on exactly the same terms.
     *
     * <p>Everything the ordinary verdict needs is here already except the Brazier's reach, which rides in the
     * survey the screen was opened with. So the client can state the ritual's refusal, its price and its odds
     * without asking, and must not believe any of it: {@code AeOverCapExtraction.perform} runs the whole check
     * again against the real world before a single point of essence moves.
     */
    private OverCapVerdict ritualVerdict() {
        List<AeExtraction.Candidate> chosen = this.menu.chosen(this.selection);
        RoomSurvey room = this.menu.room();

        return OverCapVerdict.decide(
            !this.menu.input().isEmpty(),
            AeOverCapExtraction.choiceOf(this.menu.candidates(), chosen),
            AeExtraction.allowance(room),
            room.steps(ComponentRole.BRAZIER),
            this.player.hasInfiniteMaterials() ? chosen.size() : this.menu.blankCarriers(chosen),
            AeOverCapExtraction.priceOf(AePurse.readingAltar(this.player), chosen));
    }

    /**
     * <p>The fate rides beside the mask, because it is the one thing on this screen that is a decision about
     * the <i>operation</i> rather than about an enchantment and so cannot be derived from the ticked rows. It
     * is only ever set for a purge — the flag would be ignored by the other two paths anyway, and sending it
     * regardless would put a bit on the wire whose meaning depended on something else in the same number.
     */
    private void commit() {
        if (this.selection != 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            int id = this.selection;
            if (this.isOwedFiling()) {
                id |= AltarMenu.FILE_OWED_FLAG;
            } else if (this.isPurge()) {
                id |= AltarMenu.fateBits(this.curseFate);
            }
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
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
     * <p>A row the altar can never take — a curse — is drawn and is <b>not</b> tickable. The verdict has a
     * sentence for it, but making it unclickable means the player meets that sentence by reading rather than by
     * being refused. <b>An over-cap row used to be in that company and no longer is</b>: section 5's ritual is
     * built, so the row is a real option and the greying would now be the screen lying about what the altar
     * can do.
     *
     * <p><b>Ticking one clears the other kind.</b> The two operations cannot be mixed — see {@code AltarMenu} —
     * and the alternative to clearing is a selection the player can build and nothing will take, which is a
     * refusal they caused by clicking rather than by choosing. Clearing means the panel always describes an
     * operation that exists.
     *
     * <p><b>26.2 note:</b> the signature is {@code mouseClicked(MouseButtonEvent, boolean)}. The 1.21-era
     * {@code (double, double, int)} still compiles as a method of its own and simply never runs, which is the
     * worst failure mode a rename can have — {@code @Override} is what turns it into a build error.
     */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.page == AltarLayout.Page.ARTIFACTS && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (int row = 0; row < 4; row++) {
                int y = this.topPos + 55 + row * 16;
                if (event.x() >= this.leftPos + 28 && event.x() < this.leftPos + 181
                        && event.y() >= y && event.y() < y + 16) {
                    this.artifactIndex = Math.min(this.artifactScroll + row,
                        aetherial.artifact.AeArtifactCrafting.recipes().size() - 1);
                    return true;
                }
            }
        }
        this.pointerDown = true;
        if (this.page == AltarLayout.Page.STORAGE && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            List<LibraryEntry> entries = this.menu.library().entries();
            int scroll = Math.min(this.storageScroll, Math.max(0, entries.size() - 4));
            for (int row = 0; row < 4 && scroll + row < entries.size(); row++) {
                int y = this.topPos + 101 + row * AltarLayout.ROW_HEIGHT;
                if (event.x() >= this.leftPos + AltarLayout.LEFT_MARGIN
                        && event.x() < this.leftPos + FIGURE_RIGHT
                        && event.y() >= y - 1 && event.y() < y + AltarLayout.ROW_HEIGHT - 1) {
                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                            AltarMenu.withdrawBookButtonId(scroll + row));
                        this.menu.removeFromLibrarySnapshot(entries.get(scroll + row));
                        this.storageScroll = Math.min(this.storageScroll,
                            Math.max(0, this.menu.library().distinct() - 4));
                    }
                    return true;
                }
            }
        }
        if (this.page == AltarLayout.Page.ENCHANTING && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && !this.menu.input().isEmpty()) {
            for (int slot = 0; slot < EnchantingTab.OFFERS; slot++) {
                int y = this.topPos + AltarLayout.offerY(slot);
                if (event.x() >= this.leftPos + CANDIDATE_X && event.x() < this.leftPos + FIGURE_RIGHT
                        && event.y() >= y && event.y() < y + AltarLayout.OFFER_HEIGHT - 2
                        && this.menu.offerCost(slot) > 0) {
                    this.sendEnchanting(slot);
                    return true;
                }
            }
        }
        if (this.page == AltarLayout.Page.INSCRIPTION) {
            List<Holder<Enchantment>> matches = this.matchingInscriptions();
            for (int row = 0; row < 4 && this.inscriptionScroll + row < matches.size(); row++) {
                int x = this.leftPos + inscriptionX(12);
                int y = this.topPos + 63 + 12 * row;
                if (event.x() >= x && event.x() < this.leftPos + inscriptionX(167)
                        && event.y() >= y && event.y() < y + 12) {
                    Holder<Enchantment> chosen = matches.get(this.inscriptionScroll + row);
                    this.inscriptionIndex = this.menu.inscriptionCatalog().indexOf(chosen);
                    this.inscriptionLevel = Math.max(1,
                        net.minecraft.world.item.enchantment.EnchantmentHelper
                            .getEnchantmentsForCrafting(this.menu.input()).getLevel(chosen) + 1);
                    this.inscriptionLevel = Math.min(this.inscriptionLevel,
                        AeCeilings.ceilingFor(this.player.level().registryAccess(), chosen));
                    this.saveInscriptionView();
                    this.refreshCommit();
                    return true;
                }
            }
        }
        if (this.page == AltarLayout.Page.EXTRACTION) {
            List<AeExtraction.Candidate> all = this.menu.candidates();
            int rows = Math.min(all.size(), AltarLayout.MAX_ROWS);

            for (int index = 0; index < rows; index++) {
                int rowY = this.topPos + AltarLayout.candidateY(index);
                int rowX = this.leftPos + CANDIDATE_X;
                boolean inside = event.x() >= rowX && event.x() < this.leftPos + FIGURE_RIGHT
                    && event.y() >= rowY - 1 && event.y() < rowY + AltarLayout.ROW_HEIGHT - 1;

                AeExtraction.Candidate row = all.get(index);
                if (!inside) {
                    continue;
                }

                // A cursed row cycles rather than toggles: off, move, destroy, off. Section 6 makes the fate a
                // choice taken before the ritual runs, and this is the smallest control that expresses it --
                // the alternative was a separate toggle widget, and the action line has no room for one beside
                // a price, the odds and the lock warning it is already required to carry. The row states which
                // fate is selected, so the choice is never hidden.
                if (row.curse() && !AeCurseLock.isLocked(this.menu.input(), row.enchantment())) {
                    this.cycleCurse(index);
                    return true;
                }

                if (row.takeable() || row.ritualable()) {
                    // Any tick that would mix two operations clears what was there first, so the selection is
                    // always one operation's worth. Checked against the row being turned *on* only: turning one
                    // off can never create a mix.
                    boolean turningOn = (this.selection & (1 << index)) == 0;
                    boolean owedRow = AeSealStrip.isOwed(this.menu.input(), row.enchantment());
                    if (turningOn && (this.isPurge() || this.isOwedFiling() || owedRow
                            || row.overCap() != this.isRitual()) && this.selection != 0) {
                        this.selection = 0;
                    }
                    this.selection ^= 1 << index;
                    this.refreshCommit();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean handled = super.mouseReleased(event);
        this.pointerDown = false;
        return handled;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        if (this.page == AltarLayout.Page.ARTIFACTS && mouseX >= this.leftPos + 28
                && mouseX < this.leftPos + 181 && mouseY >= this.topPos + 54 && mouseY < this.topPos + 120) {
            this.artifactScroll = Math.clamp(this.artifactScroll - (int) Math.signum(deltaY), 0,
                Math.max(0, aetherial.artifact.AeArtifactCrafting.recipes().size() - 4));
            return true;
        }
        if (this.page == AltarLayout.Page.GUIDE
                && mouseX >= this.leftPos + AltarLayout.LEFT_MARGIN
                && mouseX < this.leftPos + FIGURE_RIGHT
                && mouseY >= this.topPos + 60 && mouseY < this.topPos + 145) {
            int lines = this.font.split(GuideContent.body(this.guideChapter),
                AltarLayout.PANEL_WIDTH - 2 * AltarLayout.LEFT_MARGIN).size();
            this.guideScroll = Math.clamp(this.guideScroll - (int) Math.signum(deltaY), 0,
                Math.max(0, lines - 8));
            return true;
        }
        if (this.page == AltarLayout.Page.STORAGE
                && mouseX >= this.leftPos + AltarLayout.LEFT_MARGIN
                && mouseX < this.leftPos + FIGURE_RIGHT
                && mouseY >= this.topPos + 98 && mouseY < this.topPos + 146) {
            this.storageScroll = Math.clamp(this.storageScroll - (int) Math.signum(deltaY),
                0, Math.max(0, this.menu.library().distinct() - 4));
            return true;
        }
        if (this.page == AltarLayout.Page.INSCRIPTION && mouseX >= this.leftPos + inscriptionX(12)
                && mouseX < this.leftPos + inscriptionX(168) && mouseY >= this.topPos + 62
                && mouseY < this.topPos + 112) {
            this.inscriptionScroll = Math.clamp(this.inscriptionScroll - (int) Math.signum(deltaY),
                0, Math.max(0, this.matchingInscriptions().size() - 4));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.page == AltarLayout.Page.INSCRIPTION && this.searchBox != null
                && this.searchBox.isFocused()) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                this.searchBox.setFocused(false);
                return true;
            }
            if (event.key() == GLFW.GLFW_KEY_TAB) return super.keyPressed(event);
            // EditBox takes editing keys here. Printable characters arrive in charTyped after this event;
            // claiming their key event prevents AbstractContainerScreen from treating E as inventory-close.
            this.searchBox.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);

        int left = this.leftPos;
        int top = this.topPos;

        // Absolute coordinates: extractBackground runs before the pose is translated for the labels.
        graphics.blit(RenderPipelines.GUI_TEXTURED, AetherialEnchanting.id("textures/gui/altar_panel.png"),
            left, top, 0, 0, AltarLayout.PANEL_WIDTH, this.getImageHeight(),
            AltarLayout.PANEL_WIDTH, this.getImageHeight());

        int playerLeft = left + AltarLayout.playerLeft();
        int playerRight = left + AltarLayout.playerRight();
        int playerTop = top + AltarLayout.playerTop(ROLES);
        int playerBottom = top + AltarLayout.playerBottom(ROLES);
        // The source panel leaves this rectangle on plain stone. The outline and live model belong to the
        // screen, not the texture, so the preview always shows the actual player's skin and equipment.
        graphics.horizontalLine(playerLeft, playerRight - 1, playerTop, PANEL_DARK);
        graphics.verticalLine(playerLeft, playerTop, playerBottom - 1, PANEL_DARK);
        graphics.horizontalLine(playerLeft, playerRight - 1, playerBottom - 1, PANEL_LIGHT);
        graphics.verticalLine(playerRight - 1, playerTop, playerBottom - 1, PANEL_LIGHT);
        InventoryScreen.extractEntityInInventoryFollowsMouse(graphics,
            playerLeft, playerTop, playerRight, playerBottom, 40, 0.0F, mouseX, mouseY, this.player);

        // The rule on the room page, drawn here rather than beside the essence line it belongs to, because
        // extractBackground is the half of the screen whose coordinates are absolute -- extractLabels runs
        // inside a pose already translated by leftPos/topPos, and mixing the two conventions in one method is
        // how a divider ends up one panel-width to the left with nothing to explain it.
        if (this.page == AltarLayout.Page.ROOM) {
            int from = left + AltarLayout.LEFT_MARGIN;
            int to = left + AltarLayout.PANEL_WIDTH - AltarLayout.LEFT_MARGIN - 1;
            int y = top + AltarLayout.roomRuleY(ROLES);
            graphics.horizontalLine(from, to, y, SEPARATOR_DARK);
            graphics.horizontalLine(from, to, y + 1, SEPARATOR_LIGHT);
        }

        // Every slot gets a well, the altar's and the player's alike. Drawn from the menu's own slot list
        // rather than from the layout, so a slot that moved and a well that did not is impossible.
        for (Slot slot : this.menu.slots) {
            if (slot.isActive()) this.extractWell(graphics, left + slot.x - 1, top + slot.y - 1);
        }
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
        graphics.text(this.font, this.title, AltarLayout.LEFT_MARGIN, AltarLayout.titleY(), TEXT);
        graphics.text(this.font,
            Component.translatable("gui.aetherial.altar.tab." + this.page.name().toLowerCase(Locale.ROOT)),
            AltarLayout.LEFT_MARGIN, 27, 0xFFFFD494);

        if (this.page == AltarLayout.Page.ROOM) {
            this.extractRoom(graphics);
        } else if (this.page == AltarLayout.Page.STORAGE) {
            this.extractStorage(graphics, mouseX, mouseY);
        } else if (this.page == AltarLayout.Page.EXTRACTION) {
            this.extractRitual(graphics, mouseX, mouseY);
        } else if (this.page == AltarLayout.Page.INSCRIPTION) {
            this.extractInscription(graphics, mouseX, mouseY);
        } else if (this.page == AltarLayout.Page.ENCHANTING) {
            this.extractEnchanting(graphics, mouseX, mouseY);
        } else if (this.page == AltarLayout.Page.REPAIR) {
            this.extractRepair(graphics, mouseX, mouseY);
        } else if (this.page == AltarLayout.Page.ARTIFACTS) {
            this.extractArtifacts(graphics, mouseX, mouseY);
        } else {
            this.extractGuide(graphics);
        }
    }

    private void extractArtifacts(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        var recipes = aetherial.artifact.AeArtifactCrafting.recipes();
        graphics.text(this.font, Component.translatable("gui.aetherial.artifact.recipes"), 28, 43, TEXT);
        for (int row = 0; row < 4 && this.artifactScroll + row < recipes.size(); row++) {
            int index = this.artifactScroll + row;
            var recipe = recipes.get(index);
            int y = 55 + row * 16;
            if (index == this.artifactIndex) graphics.fill(27, y - 1, 180, y + 15, 0xFF503467);
            ItemStack result = new ItemStack(aetherial.artifact.AeArtifacts.item(recipe.id()));
            graphics.item(result, 29, y);
            graphics.text(this.font, this.fitText(result.getHoverName().getString(), 128), 48, y + 4,
                index == this.artifactIndex ? 0xFFFFD99D : TEXT);
        }
        var recipe = recipes.get(this.artifactIndex);
        graphics.text(this.font, Component.translatable("gui.aetherial.artifact.materials"), 194, 43, TEXT);
        for (int row = 0; row < recipe.ingredients().size(); row++) {
            var material = recipe.ingredients().get(row);
            int y = 55 + row * 16;
            ItemStack stack = new ItemStack(material.item());
            graphics.item(stack, 194, y);
            graphics.text(this.font, this.fitText(material.count() + " × " + stack.getHoverName().getString(), 98),
                214, y + 4, TEXT);
            if (mouseX >= this.leftPos + 193 && mouseX < this.leftPos + 312
                    && mouseY >= this.topPos + y && mouseY < this.topPos + y + 16) {
                graphics.setTooltipForNextFrame(stack.getHoverName(), mouseX, mouseY);
            }
        }
        graphics.text(this.font, this.fitText(Component.translatable(this.player.hasInfiniteMaterials()
                ? "gui.aetherial.altar.creative_free" : "gui.aetherial.artifact.offerings").getString(),
            FIGURE_RIGHT - 28), 28, 121, TEXT_ABSENT);
    }

    private void extractRepair(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        AeAltarRepair.Quote quote = this.menu.repairQuote(this.repairPool, this.player);
        graphics.text(this.font, Component.translatable("gui.aetherial.altar.repair.description"),
            AltarLayout.LEFT_MARGIN, 70, TEXT_ABSENT);
        if (quote.restored() > 0) {
            graphics.text(this.font, Component.translatable("gui.aetherial.altar.repair.restores",
                quote.restored()), AltarLayout.LEFT_MARGIN, 84, TEXT);
            Map<net.minecraft.world.item.Item, Integer> materials = new LinkedHashMap<>();
            for (AeAltarRepair.Use use : quote.uses()) {
                materials.merge(use.stack().getItem(), use.count(), Integer::sum);
            }
            List<Component> materialLines = new ArrayList<>();
            for (var material : materials.entrySet()) {
                Component line = Component.translatable("gui.aetherial.altar.repair.material",
                    new ItemStack(material.getKey()).getHoverName(), material.getValue());
                materialLines.add(line);
            }
            int visibleMaterials = Math.min(materialLines.size(), materialLines.size() > 2 ? 1 : 2);
            for (int row = 0; row < visibleMaterials; row++) {
                Component line = materialLines.get(row);
                graphics.text(this.font, this.fitText(line.getString(), FIGURE_RIGHT - AltarLayout.LEFT_MARGIN),
                    AltarLayout.LEFT_MARGIN, 99 + row * 12, TEXT);
            }
            if (materialLines.size() > 2) {
                graphics.text(this.font, Component.translatable("gui.aetherial.altar.repair.more_materials",
                    materialLines.size() - 1), AltarLayout.LEFT_MARGIN, 111, TEXT_ABSENT);
            }
            if (mouseX >= this.leftPos + AltarLayout.LEFT_MARGIN && mouseX < this.leftPos + FIGURE_RIGHT
                    && mouseY >= this.topPos + 98 && mouseY < this.topPos + 123) {
                graphics.setComponentTooltipForNextFrame(this.font, materialLines, mouseX, mouseY);
            }
            Component price = this.player.hasInfiniteMaterials() ? this.creativePrice()
                : Component.translatable("gui.aetherial.altar.repair.price",
                quote.essence(), this.essencePrice(quote.essence()));
            this.extractActionText(graphics, price, AltarLayout.actionY(),
                quote.allowed() ? TEXT : TEXT_ABSENT);
        } else {
            Component material = quote.material().isEmpty() ? Component.empty() : quote.material().getHoverName();
            this.extractActionText(graphics, Component.translatable(
                "gui.aetherial.altar.repair.refused." + quote.verdict().name().toLowerCase(Locale.ROOT),
                material), AltarLayout.actionY(), TEXT_ABSENT);
        }
        if (quote.verdict() == AeAltarRepair.Verdict.NEEDS_ESSENCE) {
            graphics.text(this.font, Component.translatable("gui.aetherial.altar.repair.needs_essence"),
                AltarLayout.LEFT_MARGIN, 147, TEXT_ABSENT);
        }
    }

    private void sendEnchanting(int choice) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                AltarMenu.ENCHANT_FLAG | choice);
        }
    }

    /**
     * The enchanting page: three offers, each showing <b>every</b> enchantment it will give rather than vanilla's
     * one clue, its price, and — when the player is under the offer's vanilla requirement — the premium they are
     * paying instead and the level that would have avoided it. The room's power sits on the title line, where the
     * other pages put what the room can do.
     *
     * <p>Nothing here decides. The lists come from the same function the server enchants with, on the seed and
     * costs the server sent; the price is {@link EnchantingTab}'s. A click the server disagrees with is refused
     * there and the page is sent the offers it would actually make.
     */
    private void extractEnchanting(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.extractFigure(graphics, Component.translatable("gui.aetherial.altar.enchanting.power",
            this.menu.enchantingPower(), EnchantingTab.MAX_POWER), AltarLayout.allowanceY(), TEXT_ABSENT);

        ItemStack item = this.menu.input();
        if (item.isEmpty() || !item.isEnchantable()) {
            graphics.text(this.font, Component.translatable(item.isEmpty()
                    ? "gui.aetherial.altar.enchanting.empty" : "gui.aetherial.altar.enchanting.not_enchantable"),
                AltarLayout.LEFT_MARGIN, AltarLayout.offerY(0) + 2, TEXT_ABSENT);
        } else {
            for (int slot = 0; slot < EnchantingTab.OFFERS; slot++) {
                this.extractOffer(graphics, slot, mouseX, mouseY);
            }
        }

        // The lapis line: what the well holds, and what the room's storage will make up when it runs out.
        int textX = AltarLayout.lapisSlotX() + AltarLayout.SLOT + AltarLayout.SEPARATOR_GAP;
        Component lapisLine = this.player.hasInfiniteMaterials() ? this.creativePrice()
            : Component.translatable("gui.aetherial.altar.enchanting.lapis",
            this.menu.lapisInWell(), this.menu.lapisAvailable() - this.menu.lapisInWell());
        graphics.text(this.font, this.fitText(lapisLine.getString(), AltarLayout.buttonX() - textX
                - AltarLayout.SEPARATOR_GAP),
            textX, AltarLayout.actionY() + (AltarLayout.BUTTON_HEIGHT - 8) / 2, TEXT_ABSENT);
    }

    /** One offer: its enchantments on the first line and the price at the right, the premium's reason below. */
    private void extractOffer(GuiGraphicsExtractor graphics, int slot, int mouseX, int mouseY) {
        int y = AltarLayout.offerY(slot);
        int cost = this.menu.offerCost(slot);
        List<net.minecraft.world.item.enchantment.EnchantmentInstance> offer = this.menu.offer(slot);
        int localX = mouseX - this.leftPos;
        int localY = mouseY - this.topPos;
        boolean hovered = localX >= CANDIDATE_X && localX < FIGURE_RIGHT
            && localY >= y && localY < y + AltarLayout.OFFER_HEIGHT - 2;

        boolean fourth = slot == EnchantingTab.FOURTH;
        if (cost <= 0 || offer.isEmpty()) {
            // The fourth offer is the altar's own and borrows past the cap, so it waits for a Brazier -- and says so,
            // because a row reading "no offer" would hide the one component that would make it appear.
            boolean needsBrazier = fourth && !this.menu.room().has(ComponentRole.BRAZIER);
            graphics.text(this.font, Component.translatable(needsBrazier
                    ? "gui.aetherial.altar.enchanting.needs_brazier" : "gui.aetherial.altar.enchanting.no_offer"),
                CANDIDATE_X + CANDIDATE_INSET, y + 2, TEXT_ABSENT);
            return;
        }

        int levels = EnchantingTab.levelPrice(slot, cost, this.player.experienceLevel);
        int lapisCost = EnchantingTab.lapisPrice(slot);
        boolean premium = !this.player.hasInfiniteMaterials() && levels > slot + 1;
        boolean affordable = this.player.hasInfiniteMaterials()
            || (this.player.experienceLevel >= levels && this.menu.lapisAvailable() >= lapisCost
                && (!fourth || AePurse.reading(this.player).essence() >= EnchantingTab.FOURTH_ESSENCE));
        if (hovered && affordable) {
            graphics.fill(CANDIDATE_X, y, FIGURE_RIGHT, y + AltarLayout.OFFER_HEIGHT - 2, 0xFF2C203E);
        }

        Component price = this.player.hasInfiniteMaterials() ? this.creativePrice() : fourth
            ? Component.translatable("gui.aetherial.altar.enchanting.rite_price", levels, lapisCost,
                this.essencePrice(EnchantingTab.FOURTH_ESSENCE))
            : Component.translatable("gui.aetherial.altar.enchanting.price", levels, lapisCost);
        this.extractFigure(graphics, price, y + 2,
            !affordable ? 0xFFFFA998 : premium || fourth ? 0xFF000000 | AeColours.AETHERIAL : TEXT);

        List<String> names = new ArrayList<>();
        for (var instance : offer) {
            names.add(net.minecraft.world.item.enchantment.Enchantment.getFullname(instance.enchantment(),
                instance.level()).getString());
        }
        int nameWidth = FIGURE_RIGHT - this.font.width(price) - AltarLayout.SEPARATOR_GAP
            - (CANDIDATE_X + CANDIDATE_INSET);
        graphics.text(this.font, this.fitText(String.join(", ", names), nameWidth),
            CANDIDATE_X + CANDIDATE_INSET, y + 2, affordable ? TEXT : TEXT_ABSENT);

        // The premium's reason, so a player paying five levels knows what would have made it three. The fourth
        // offer's line says what it is instead: a rite at the altar, which the others are not.
        if (fourth && !premium) {
            graphics.text(this.font, this.fitText(Component.translatable(
                    "gui.aetherial.altar.enchanting.rite_hint").getString(),
                    FIGURE_RIGHT - CANDIDATE_X - CANDIDATE_INSET),
                CANDIDATE_X + CANDIDATE_INSET, y + 11, TEXT_ABSENT);
        }
        if (premium) {
            graphics.text(this.font, this.fitText(Component.translatable(
                    "gui.aetherial.altar.enchanting.premium", cost, slot + 1).getString(),
                    FIGURE_RIGHT - CANDIDATE_X - CANDIDATE_INSET),
                CANDIDATE_X + CANDIDATE_INSET, y + 11, TEXT_ABSENT);
        }

        if (hovered) {
            List<Component> lines = new ArrayList<>();
            for (var instance : offer) {
                lines.add(net.minecraft.world.item.enchantment.Enchantment.getFullname(instance.enchantment(),
                    instance.level()));
            }
            lines.add(price);
            graphics.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
        }
    }

    private void extractGuide(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, GuideContent.title(this.guideChapter), AltarLayout.LEFT_MARGIN,
            46, 0xFFFFD494);
        var lines = this.font.split(GuideContent.body(this.guideChapter),
            AltarLayout.PANEL_WIDTH - 2 * AltarLayout.LEFT_MARGIN);
        for (int index = this.guideScroll; index < Math.min(lines.size(), this.guideScroll + 8); index++) {
            graphics.text(this.font, lines.get(index), AltarLayout.LEFT_MARGIN,
                61 + (index - this.guideScroll) * 10, TEXT, false);
        }
        graphics.text(this.font, GuideContent.label("chapter", this.guideChapter + 1, GuideContent.count()),
            AltarLayout.LEFT_MARGIN + 59, 149, TEXT_ABSENT);
    }

    /** Nearby ordinary-book stock and every enchanted book held in the room's shelves. */
    private void extractStorage(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int capacity = this.menu.room().capacity(ComponentRole.SHELF, Library.BOOKS_PER_SHELF);
        graphics.text(this.font, Component.translatable("gui.aetherial.altar.storage.ordinary"),
            AltarLayout.LEFT_MARGIN, 45, TEXT);
        this.extractFigure(graphics,
            Component.translatable("gui.aetherial.altar.storage.ordinary_count", this.menu.blankBooks(), this.menu.blankRunes()),
            45, TEXT);
        graphics.text(this.font, Component.translatable("gui.aetherial.altar.storage.enchanted"),
            AltarLayout.LEFT_MARGIN, 57, TEXT);
        this.extractFigure(graphics,
            Component.translatable("gui.aetherial.altar.storage.enchanted_count",
                this.menu.library().size(), capacity),
            57, this.menu.library().isOverCapacity(capacity) ? 0xFFFF8E86 : TEXT);

        graphics.text(this.font, Component.translatable("gui.aetherial.altar.storage.recipe_items"),
            AltarLayout.LEFT_MARGIN, 69, TEXT);
        AeInscription.Offerings stock = this.menu.ritualStock();
        this.extractStoredIngredient(graphics, new ItemStack(Items.LAPIS_LAZULI), stock.lapis(),
            AltarLayout.LEFT_MARGIN, 78, mouseX, mouseY);
        this.extractStoredIngredient(graphics, new ItemStack(Items.AMETHYST_SHARD), stock.amethyst(),
            AltarLayout.LEFT_MARGIN + 70, 78, mouseX, mouseY);
        this.extractStoredIngredient(graphics, new ItemStack(Items.DIAMOND), stock.diamonds(),
            AltarLayout.LEFT_MARGIN + 140, 78, mouseX, mouseY);
        this.extractStoredIngredient(graphics, new ItemStack(AeItems.AETHERIAL_TOME.get()), stock.tomes(),
            AltarLayout.LEFT_MARGIN + 210, 78, mouseX, mouseY);

        graphics.horizontalLine(AltarLayout.LEFT_MARGIN, FIGURE_RIGHT - 1, 96, SEPARATOR_DARK);
        graphics.horizontalLine(AltarLayout.LEFT_MARGIN, FIGURE_RIGHT - 1, 97, SEPARATOR_LIGHT);

        List<LibraryEntry> entries = this.menu.library().entries();
        int scroll = Math.min(this.storageScroll, Math.max(0, entries.size() - 4));
        if (entries.isEmpty()) {
            graphics.text(this.font, Component.translatable("gui.aetherial.altar.storage.empty"),
                AltarLayout.LEFT_MARGIN, 103, TEXT_ABSENT);
            return;
        }
        for (int row = 0; row < 4 && scroll + row < entries.size(); row++) {
            LibraryEntry entry = entries.get(scroll + row);
            int y = 101 + row * AltarLayout.ROW_HEIGHT;
            boolean hovered = mouseX >= this.leftPos + AltarLayout.LEFT_MARGIN
                && mouseX < this.leftPos + FIGURE_RIGHT
                && mouseY >= this.topPos + y - 1
                && mouseY < this.topPos + y + AltarLayout.ROW_HEIGHT - 1;
            if (hovered) {
                graphics.fill(AltarLayout.LEFT_MARGIN - 1, y - 1, FIGURE_RIGHT, y + 10, 0xFF503467);
            }
            Component name = AeLibrary.displayName(this.player.level().registryAccess(), entry);
            graphics.text(this.font, this.fitText(name.getString(), 230),
                AltarLayout.LEFT_MARGIN, y, hovered ? 0xFFFFD99D : TEXT);
            this.extractFigure(graphics, Component.literal("×" + this.menu.library().count(entry)), y,
                hovered ? 0xFFFFD99D : TEXT);
            if (hovered) {
                graphics.setComponentTooltipForNextFrame(this.font,
                    List.of(Component.translatable("gui.aetherial.altar.storage.withdraw")), mouseX, mouseY);
            }
        }
        if (entries.size() > 4) {
            int trackTop = 101;
            int trackHeight = 44;
            int thumbHeight = Math.max(7, 4 * trackHeight / entries.size());
            int thumbY = trackTop + scroll * (trackHeight - thumbHeight) / (entries.size() - 4);
            graphics.fill(FIGURE_RIGHT - 3, trackTop, FIGURE_RIGHT - 1, trackTop + trackHeight,
                0xFF3D2D53);
            graphics.fill(FIGURE_RIGHT - 4, thumbY, FIGURE_RIGHT, thumbY + thumbHeight,
                0xFFB982E8);
        }
    }

    private void extractStoredIngredient(GuiGraphicsExtractor graphics, ItemStack stack, int count,
                                         int x, int y, int mouseX, int mouseY) {
        graphics.item(stack, x, y);
        graphics.text(this.font, "×" + count, x + 16, y + 7, count > 0 ? TEXT : TEXT_ABSENT);
        if (mouseX >= this.leftPos + x && mouseX < this.leftPos + x + 58
                && mouseY >= this.topPos + y && mouseY < this.topPos + y + 16) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(stack.getHoverName()), mouseX, mouseY);
        }
    }

    private void extractInscription(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        List<Holder<Enchantment>> matches = this.matchingInscriptions();
        int scroll = Math.min(this.inscriptionScroll, Math.max(0, matches.size() - 4));
        if (matches.isEmpty()) {
            graphics.text(this.font, Component.translatable("gui.aetherial.altar.inscription.empty"),
                inscriptionX(13), 68, TEXT_ABSENT);
        }
        for (int row = 0; row < 4 && row + scroll < matches.size(); row++) {
            Holder<Enchantment> entry = matches.get(row + scroll);
            int y = 63 + 12 * row;
            boolean chosen = this.inscriptionIndex == this.menu.inscriptionCatalog().indexOf(entry);
            if (chosen) {
                graphics.fill(inscriptionX(11), y - 1, inscriptionX(168), y + 10, 0xFF503467);
            }
            String name = this.fitText(entry.value().description().getString(),
                inscriptionX(152) - inscriptionX(17));
            graphics.text(this.font, name, inscriptionX(17), y, chosen ? 0xFFFFD99D : TEXT);
            if (mouseX >= this.leftPos + inscriptionX(12)
                    && mouseX < this.leftPos + inscriptionX(168)
                    && mouseY >= this.topPos + y && mouseY < this.topPos + y + 11) {
                this.extractInscriptionTooltip(graphics, entry, mouseX, mouseY);
            }
        }
        if (matches.size() > 4) {
            int trackTop = 63;
            int trackHeight = 46;
            int thumbHeight = Math.max(7, 4 * trackHeight / matches.size());
            int thumbY = trackTop + scroll * (trackHeight - thumbHeight) / (matches.size() - 4);
            graphics.fill(inscriptionX(171), trackTop, inscriptionX(173), trackTop + trackHeight,
                0xFF3D2D53);
            graphics.fill(inscriptionX(170), thumbY, inscriptionX(174), thumbY + thumbHeight,
                0xFFB982E8);
        }

        Holder<Enchantment> selected = this.selectedInscription();
        if (selected == null) {
            graphics.text(this.font, Component.translatable("gui.aetherial.altar.inscription.choose"),
                inscriptionX(182), 64, TEXT_ABSENT);
            graphics.text(this.font, Component.translatable("gui.aetherial.altar.inscription.hint"),
                inscriptionX(12), 120, TEXT_ABSENT);
            return;
        }

        boolean risky = AeBacklash.canBacklash(this.player.level().registryAccess(),
            selected, this.inscriptionLevel);
        String name = this.fitText(selected.value().description().getString(), risky ? 86 : 96);
        graphics.text(this.font, name, inscriptionX(181), 63, 0xFFFFD99D);
        if (risky) {
            graphics.text(this.font, "!", inscriptionX(261), 63, 0xFFFFB06A);
        }
        if (mouseX >= this.leftPos + inscriptionX(180)
                && mouseX < this.leftPos + inscriptionX(268)
                && mouseY >= this.topPos + 61 && mouseY < this.topPos + 73) {
            this.extractInscriptionTooltip(graphics, selected, mouseX, mouseY);
        }
        String level = Component.translatable("gui.aetherial.altar.inscription.level", this.inscriptionLevel)
            .getString();
        graphics.text(this.font, level, inscriptionX(224) - this.font.width(level) / 2, 75, TEXT);

        AeInscription.Verdict verdict = this.menu.inscriptionVerdict(selected,
            this.inscriptionLevel, this.inscriptionSource, this.player);
        InscriptionCost.Price price = null;
        try {
            price = AeInscription.price(this.menu.input(), selected,
                this.inscriptionLevel, this.inscriptionSource);
        } catch (IllegalArgumentException ignored) {
            // A selected level can become invalid when the item in the well changes.
        }
        if (price != null && this.inscriptionSource == AeInscription.Source.CRAFT && !this.player.hasInfiniteMaterials()) {
            var need = price.ingredients();
            var have = this.menu.offerings();
            this.extractIngredient(graphics, new ItemStack(Items.LAPIS_LAZULI), need.lapis(), have.lapis(),
                inscriptionX(181), 85);
            this.extractIngredient(graphics, new ItemStack(Items.AMETHYST_SHARD), need.amethyst(),
                have.amethyst(), inscriptionX(225), 85);
            this.extractIngredient(graphics, new ItemStack(Items.DIAMOND), need.diamonds(), have.diamonds(),
                inscriptionX(181), 102);
            if (need.tomes() > 0) {
                this.extractIngredient(graphics, new ItemStack(AeItems.AETHERIAL_TOME.get()),
                    need.tomes(), have.tomes(), inscriptionX(225), 102);
            } else if (selected.is(aetherial.enchant.AeEnchantments.PHANTOM_MANTLE)) {
                this.extractIngredient(graphics, new ItemStack(Items.ELYTRA), 1, have.elytra(),
                    inscriptionX(225), 102);
            }
            String artifact = AeInscription.artifactFor(this.menu.input(), selected, this.inscriptionLevel);
            if (artifact != null) {
                ItemStack requiredArtifact = new ItemStack(aetherial.artifact.AeArtifacts.item(artifact));
                this.extractIngredient(graphics, requiredArtifact, 1,
                    have.artifacts().getOrDefault(artifact, 0), inscriptionX(181), 119);
                if (mouseX >= this.leftPos + inscriptionX(181) && mouseX < this.leftPos + inscriptionX(225)
                        && mouseY >= this.topPos + 119 && mouseY < this.topPos + 135) {
                    graphics.setComponentTooltipForNextFrame(this.font, List.of(requiredArtifact.getHoverName()), mouseX, mouseY);
                }
            }
        } else {
            graphics.text(this.font, this.player.hasInfiniteMaterials() ? this.creativePrice()
                    : Component.translatable("gui.aetherial.altar.inscription.library_hint"),
                inscriptionX(181), 94, TEXT_ABSENT);
        }

        String status = price == null
            ? Component.translatable("gui.aetherial.altar.inscription.refused."
                + verdict.name().toLowerCase(Locale.ROOT)).getString()
            : this.player.hasInfiniteMaterials() ? this.creativePrice().getString()
            : Component.translatable("gui.aetherial.altar.inscription.price",
                this.essencePrice(price.essence()), this.levelPrice(price.experience())).getString();
        this.extractActionText(graphics, Component.literal(status), AltarLayout.actionY() + 4,
            verdict.allowed() ? 0xFFB7E4C0 : 0xFFFFA998);
        if (!verdict.allowed() && price != null) {
            String refusal = Component.translatable("gui.aetherial.altar.inscription.refused."
                + verdict.name().toLowerCase(Locale.ROOT)).getString();
            graphics.text(this.font, this.fitText(refusal, FIGURE_RIGHT - AltarLayout.LEFT_MARGIN),
                AltarLayout.LEFT_MARGIN, 149, 0xFFFFA998);
        } else if (AeSealStrip.sealWouldStrip(this.player.level().registryAccess(), this.menu.input(), selected,
                this.inscriptionLevel)) {
            // Still-open 27: the seal takes Mending with it. Said before the commit, on the line a refusal would
            // use, because an enchantment leaving the item is exactly the kind of thing a player must not find
            // out about afterwards -- and which of the two outcomes it is depends on the shelves.
            String note = Component.translatable(
                aetherial.enchant.MendingFiling.atSeal(this.player.hasInfiniteMaterials() ? 1 : this.menu.blankBooks(),
                    this.libraryRoom()).files()
                    ? "gui.aetherial.altar.inscription.seal_files_mending"
                    : "gui.aetherial.altar.inscription.seal_owes_mending").getString();
            graphics.text(this.font, this.fitText(note, FIGURE_RIGHT - AltarLayout.LEFT_MARGIN),
                AltarLayout.LEFT_MARGIN, 149, 0xFF000000 | AeColours.AETHERIAL);
        }
    }

    private void extractIngredient(GuiGraphicsExtractor graphics, ItemStack stack,
                                   int needed, int available, int x, int y) {
        if (needed == 0) return;
        graphics.item(stack, x, y);
        graphics.text(this.font, this.fitText(Integer.toString(available) + "/" + needed,
                FIGURE_RIGHT - x - 14),
            x + 14, y + 7, available >= needed ? 0xFFB7E4C0 : 0xFFFFA998);
    }

    private void extractInscriptionTooltip(GuiGraphicsExtractor graphics, Holder<Enchantment> enchantment,
                                           int mouseX, int mouseY) {
        List<Component> details = LookupDescription.lines(this.player.level().registryAccess(),
            enchantment, Math.min(this.inscriptionLevel,
                AeCeilings.ceilingFor(this.player.level().registryAccess(), enchantment)), this.menu.input());
        List<Component> preview = new ArrayList<>(List.of(details.get(0), details.get(2), details.get(3)));
        if (AeBacklash.canBacklash(this.player.level().registryAccess(), enchantment, this.inscriptionLevel)) {
            preview.add(Component.translatable("gui.aetherial.altar.inscription.danger"));
        }
        graphics.setComponentTooltipForNextFrame(this.font, preview, mouseX, mouseY);
    }

    /** Section 2's panel: one line per role, then the player's own essence below a rule. */
    private void extractRoom(GuiGraphicsExtractor graphics) {
        RoomSurvey room = this.menu.room();
        ComponentRole[] roles = ComponentRole.values();

        for (int index = 0; index < roles.length; index++) {
            this.extractRoleRow(graphics, room, roles[index], AltarLayout.roleY(index));
        }

        // The player's essence bank -- section 10's "the altar's GUI is where the pool is viewed and spent".
        //
        // Below a rule, because it is a different kind of fact from everything above it. Every other line on
        // this page describes the room the player is standing in; this one describes the player, and follows
        // them to every other altar they ever build. In the same list it would invite being read as something
        // this altar holds, which is precisely the misreading section 10 settled against.
        //
        // Live, unlike the survey above it: the room is a snapshot taken when the screen opened (see AltarMenu)
        // but the bank is a synced attachment, so it is re-read every frame. That asymmetry is worth knowing
        // rather than hiding -- one costs a rescan and the other costs a field read.
        //
        // A level, not a point total, because that is the unit essence is read in (settled 2026-09-21). The HUD
        // tank shows the same number and both take it from EssenceLevels, so the two cannot disagree.
        int y = AltarLayout.essenceY(roles.length);
        graphics.text(this.font, Component.translatable("gui.aetherial.altar.essence"),
            AltarLayout.LEFT_MARGIN, y, TEXT);
        this.extractFigure(graphics,
            Component.literal(String.valueOf(EssenceLevels.levelFor(AeEssence.balance(this.player)))), y, TEXT);
    }

    /**
     * One role's line: its name, and one figure carrying both how many the room has and what that comes to.
     *
     * <p><b>The qualifier is in the figure, which is what folding the second line away amounts to.</b> An
     * absent role's figure <i>is</i> what it would unlock — "no curse purging" — because a qualifier that says
     * the operation is unavailable has already said the count is zero, and "none · no curse purging" would be
     * saying it twice on a line with no room to. A present Brazier or Shelf keeps its count and gains its
     * qualifier after a separator, because for those two the count alone cannot answer the question a player
     * actually has: the power curve diminishes, so four Braziers reach two levels and nine reach three, and
     * nobody derives that from a tally.
     *
     * <p>The effective figure is shown <b>only when it differs from the count</b>. A room with nothing walled
     * in would otherwise be a column of "4 (4.0)", which trains a player to stop reading the number at exactly
     * the moment it starts mattering. A dimmed figure replaces the qualifier rather than joining it — the walls
     * are the more urgent of the two things to say, and saying both would put the line back over the width.
     *
     * <p>A role on the capacity curve is never asked for a dimmed figure. {@link RoomSurvey#effectiveCount}
     * would answer, but section 14's rule is that storage is not the kind of quantity dimming describes, and
     * showing a dimmed shelf count would contradict the rule this panel exists to teach.
     */
    private void extractRoleRow(GuiGraphicsExtractor graphics, RoomSurvey room, ComponentRole role, int y) {
        Component name = Component.translatable("gui.aetherial.altar.role." + role.componentName());
        int count = room.count(role);

        if (count == 0) {
            this.extractRoleNameAndFigure(graphics, name,
                Component.translatable("gui.aetherial.altar.unlocks." + role.componentName()),
                y, TEXT_ABSENT, TEXT_ABSENT);
            return;
        }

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
            figure = switch (role) {
                case BRAZIER -> Component.translatable("gui.aetherial.altar.count_reach",
                    String.valueOf(count), String.valueOf(room.steps(role)));
                case SHELF -> Component.translatable("gui.aetherial.altar.count_books",
                    String.valueOf(count), String.valueOf(this.menu.librarySize()),
                    String.valueOf(room.capacity(role, Library.BOOKS_PER_SHELF)));
                default -> Component.literal(String.valueOf(count));
            };
        }

        // The dimmed figure takes the mod's own violet, because it is the one thing on this page a player is
        // meant to go and look at. AeColours is the single home for that value -- see still-open 24. The alpha
        // byte is added here because AeColours holds RGB without it, which is what the tooltip tint wants.
        this.extractRoleNameAndFigure(graphics, name, figure, y, TEXT,
            dimmed ? 0xFF000000 | AeColours.AETHERIAL : TEXT);
    }

    /** Trims the left label to the live width of its right-aligned figure, preserving a clear gap between them. */
    private void extractRoleNameAndFigure(GuiGraphicsExtractor graphics, Component name, Component figure,
                                         int y, int nameColour, int figureColour) {
        int maxNameWidth = Math.max(0, FIGURE_RIGHT - AltarLayout.LEFT_MARGIN
            - AltarLayout.SEPARATOR_GAP - this.font.width(figure));
        graphics.text(this.font, this.fitText(name.getString(), maxNameWidth),
            AltarLayout.LEFT_MARGIN, y, nameColour);
        this.extractFigure(graphics, figure, y, figureColour);
    }

    /**
     * Section 5's page: what this room can pull, the rows, and the price or the refusal.
     *
     * <p><b>The allowance shares the title's line</b>, which is the only spare space left — and it states the
     * figure even when it is zero, for the same reason the Brazier's reach does. A room with one walled-in
     * Unbinding Stone and a room with none are different situations and a player has to be able to tell them
     * apart; the room page already says "no extraction" when there is no stone at all, so this says what the
     * stones there are actually come to.
     */
    private void extractRitual(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.extractHeadline(graphics);

        List<AeExtraction.Candidate> all = this.menu.candidates();
        int rows = Math.min(all.size(), AltarLayout.MAX_ROWS);
        for (int index = 0; index < rows; index++) {
            this.extractCandidateRow(graphics, all.get(index), index, mouseX, mouseY);
        }

        this.extractPriceOrRefusal(graphics);
    }

    /**
     * One enchantment on the item: a tick box, its name and level, and what pulling it costs.
     *
     * <p>A curse is drawn greyed with no box. It is <b>listed rather than hidden</b> because a player who
     * cannot see the curse on their found sword cannot understand why the altar will not touch it, and section
     * 6 wants them to go looking for the operation that will.
     *
     * <p><b>An over-cap row carries a box and its own price.</b> It used to be greyed beside the curse, which
     * was true while section 5's ritual was an honest gap and became a lie the moment that ritual was built.
     * Its price is the one the ritual actually charges — several times the ordinary figure — drawn in the mod's
     * violet, so the difference is visible on the row rather than only after the row is ticked.
     */
    private void extractCandidateRow(GuiGraphicsExtractor graphics, AeExtraction.Candidate candidate, int index,
            int mouseX, int mouseY) {
        int y = AltarLayout.candidateY(index);
        boolean locked = candidate.curse() && AeCurseLock.isLocked(this.menu.input(), candidate.enchantment());
        boolean tickable = candidate.takeable() || candidate.ritualable() || (candidate.curse() && !locked);
        boolean ticked = (this.selection & (1 << index)) != 0;
        int localMouseX = mouseX - this.leftPos;
        int localMouseY = mouseY - this.topPos;
        boolean hovered = tickable && localMouseX >= CANDIDATE_X && localMouseX < FIGURE_RIGHT
            && localMouseY >= y - 1 && localMouseY < y + AltarLayout.ROW_HEIGHT - 1;

        if (ticked || hovered) {
            graphics.fill(CANDIDATE_X, y - 1, FIGURE_RIGHT, y + AltarLayout.ROW_HEIGHT - 1,
                ticked ? 0xFF2C203E : 0xFF211A30);
        }
        if (tickable) {
            this.extractSelectionDiamond(graphics, CANDIDATE_X + CANDIDATE_INSET, y + 1, ticked, hovered);
        }

        boolean owed = AeSealStrip.isOwed(this.menu.input(), candidate.enchantment());
        Component right;
        if (locked) {
            right = Component.translatable("gui.aetherial.altar.curse_locked");
        } else if (owed) {
            right = Component.translatable("gui.aetherial.altar.row_owed");
        } else if (candidate.curse()) {
            // The row names the fate it is set to, which is what keeps the three-state click legible: a control
            // whose state a player cannot read is a control they will click past.
            right = ticked
                ? Component.translatable(switch (this.curseFate) {
                    case TO_LIBRARY -> "gui.aetherial.altar.curse_to_library";
                    case TO_BOOK -> "gui.aetherial.altar.curse_to_book";
                    case DESTROYED -> "gui.aetherial.altar.curse_destroy";
                })
                : Component.translatable("gui.aetherial.altar.curse");
        } else if (candidate.overCap()) {
            right = Component.translatable("gui.aetherial.altar.row_price",
                this.essencePrice(ExtractionCost.ritualEssenceFor(candidate.level(), candidate.depth())),
                this.levelPrice(ExtractionCost.ritualExperienceFor(candidate.level(), candidate.depth())));
        } else if (candidate.aetherialTier()) {
            right = Component.translatable("gui.aetherial.altar.row_price",
                this.essencePrice(ExtractionCost.essenceFor(candidate.level())),
                this.levelPrice(ExtractionCost.experienceFor(candidate.level())));
        } else {
            right = Component.translatable("gui.aetherial.altar.row_essence_price",
                this.essencePrice(ExtractionCost.essenceFor(candidate.level())));
        }

        int rightWidth = this.font.width(right);
        int nameWidth = Math.max(0, FIGURE_RIGHT - rightWidth - AltarLayout.SEPARATOR_GAP
            - (CANDIDATE_X + CANDIDATE_INSET + TICK));
        graphics.text(this.font,
            this.fitText(candidate.enchantment().value().description().getString(), nameWidth),
            CANDIDATE_X + CANDIDATE_INSET + TICK, y + 1, tickable ? TEXT : TEXT_ABSENT);

        // A row that is not an ordinary pull takes the mod's violet rather than the grey an ordinary price
        // does. On a curse it says "there is another way to do this"; on an over-cap level it says "this
        // figure is not the one above it", which is the whole of what a player needs to notice before they
        // gamble. AeColours is the single home for that value -- still-open 24.
        this.extractFigure(graphics, right, y + 1,
            candidate.takeable() && !owed ? TEXT_ABSENT : 0xFF000000 | AeColours.AETHERIAL);
    }

    /** The selector itself is a rhombus; a tick inside it shows the selected state. */
    private void extractSelectionDiamond(GuiGraphicsExtractor graphics, int x, int y,
            boolean selected, boolean hovered) {
        int edge = selected || hovered ? 0xFFC99AF5 : 0xFF806A99;
        int centre = selected ? 0xFF68468E : WELL_FILL;
        for (int row = 0; row < 8; row++) {
            int spread = Math.min(row, 7 - row);
            int from = x + 3 - spread;
            int to = x + 4 + spread;
            graphics.horizontalLine(from, to, y + row, centre);
            graphics.horizontalLine(from, from, y + row, edge);
            graphics.horizontalLine(to, to, y + row, edge);
        }
        if (selected) {
            int mark = 0xFFFFE9B5;
            graphics.fill(x + 2, y + 3, x + 3, y + 4, mark);
            graphics.fill(x + 3, y + 4, x + 4, y + 5, mark);
            graphics.fill(x + 4, y + 3, x + 5, y + 4, mark);
            graphics.fill(x + 5, y + 2, x + 6, y + 3, mark);
        }
    }

    /**
     * What the selection costs, or the one sentence saying why it cannot be paid.
     *
     * <p>Left-aligned on the button's own line rather than above it, which is the twelve pixels that brought
     * this panel under vanilla's tallest. The button is right-aligned and narrow, so neither has to be sized
     * for the other and a long refusal has the rest of the line.
     */
    private void extractPriceOrRefusal(GuiGraphicsExtractor graphics) {
        // Nudged down so the text sits on the button's centre line rather than on its top edge.
        int y = AltarLayout.actionY() + (AltarLayout.BUTTON_HEIGHT - 8) / 2;
        List<AeExtraction.Candidate> chosen = this.menu.chosen(this.selection);

        if (this.player.hasInfiniteMaterials() && this.allowed()) {
            this.extractActionText(graphics, this.creativePrice(), y, TEXT);
            return;
        }
        if (this.isOwedFiling()) {
            var owed = this.owedVerdict();
            this.extractActionText(graphics, Component.translatable(owed.files()
                    ? "gui.aetherial.altar.owed_price" : owed.messageKey()),
                y, owed.files() ? 0xFF000000 | AeColours.AETHERIAL : TEXT_ABSENT);
            return;
        }
        if (this.isPurge()) {
            this.extractPurgePriceOrRefusal(graphics, y);
            return;
        }
        if (this.isRitual()) {
            this.extractRitualPriceOrRefusal(graphics, chosen, y);
            return;
        }

        ExtractionVerdict verdict = this.verdict();
        if (verdict.allowed()) {
            int[] levels = chosen.stream().mapToInt(AeExtraction.Candidate::level).toArray();
            int experience = AeExtraction.experienceFor(chosen);
            Component price = experience == 0
                ? Component.translatable("gui.aetherial.altar.essence_price",
                    this.essencePrice(ExtractionCost.essenceForAll(levels)))
                : Component.translatable("gui.aetherial.altar.price",
                    this.essencePrice(ExtractionCost.essenceForAll(levels)), this.levelPrice(experience));
            this.extractActionText(graphics, price, y, TEXT);
            return;
        }

        this.extractActionText(graphics,
            Component.translatable("gui.aetherial.altar.refused." + verdict.name().toLowerCase(Locale.ROOT)),
            y, TEXT_ABSENT);
    }

    /**
     * The ritual's own line: what it stakes, and what the odds are.
     *
     * <p><b>The odds share the price's line rather than sitting anywhere else</b>, because they are part of the
     * price. Section 5 makes failure cost exactly this much and return the item untouched, so "468 essence,
     * 1980 xp" is only half a sentence without "83% to succeed" beside it — and a player who reads the first
     * half and presses the button has been given a gamble they did not know they were taking.
     *
     * <p>Drawn in the mod's violet for the same reason the row's figure is: everything else on this line is an
     * ordinary transaction, and this one is not.
     */
    private void extractRitualPriceOrRefusal(GuiGraphicsExtractor graphics, List<AeExtraction.Candidate> chosen,
                                             int y) {
        OverCapVerdict verdict = this.ritualVerdict();

        if (!verdict.allowed()) {
            this.extractActionText(graphics, Component.translatable(
                "gui.aetherial.altar.ritual_refused." + verdict.name().toLowerCase(Locale.ROOT)), y, TEXT_ABSENT);
            return;
        }

        this.extractActionText(graphics, Component.translatable("gui.aetherial.altar.ritual_price",
            this.essencePrice(AeOverCapExtraction.essenceFor(chosen)),
            this.levelPrice(AeOverCapExtraction.experienceFor(chosen))),
            y, 0xFF000000 | AeColours.AETHERIAL);
    }

    /**
     * Section 6's line, and <b>the warning is a requirement rather than a nicety</b>.
     *
     * <p>The section is explicit: the permanent lock <i>must be stated plainly in the ritual GUI before the
     * player commits, with the current odds shown</i>, because a rare permanent loss the player was warned
     * about is tense and the same loss unannounced is a trap — and players never forgive a trap. So the line
     * carries three figures rather than the usual two: the price, the chance of succeeding, and the all-in
     * chance that committing ends with the curse on for ever.
     *
     * <p>That third figure is the <i>unconditional</i> one, not the conditional one {@code CurseRemoval} rolls
     * with. The conditional figure would understate the thing being warned about, and the failure chance alone
     * would not mention it at all.
     *
     * <p>Drawn in the danger red rather than the mod's violet — {@code AeColours} is the single home for both,
     * and this is the one line on the panel that is not an invitation.
     */
    private void extractPurgePriceOrRefusal(GuiGraphicsExtractor graphics, int y) {
        CurseVerdict verdict = this.curseVerdict();

        if (!verdict.allowed()) {
            this.extractActionText(graphics, Component.translatable(
                "gui.aetherial.altar.curse_refused." + verdict.name().toLowerCase(Locale.ROOT)), y, TEXT_ABSENT);
            return;
        }

        this.extractActionText(graphics, Component.translatable("gui.aetherial.altar.curse_price",
            this.essencePrice(CurseRemoval.ESSENCE), this.levelPrice(CurseRemoval.EXPERIENCE)), y,
            0xFF000000 | AeColours.DANGER);
    }

    /**
     * The figure on the title's line: what this room does per ritual, or — once a gamble is selected — its odds.
     *
     * <p><b>The odds live up here because the action line could not hold them.</b> That line starts at the left
     * margin and stops where the commit button begins, which is 184 pixels; "Stakes 60 essence and 320 xp ·
     * 72% to succeed · 2% to lock it on for good" is well over twice that, so it would have run under the button
     * and off the panel. The title's line is the only other horizontal space the page has, and it is spare
     * precisely when it is needed: its usual figure is the batch size, which is always one for both of the
     * rituals and so says nothing the player needs.
     *
     * <p>So the two halves split along what they are: <b>the price on the action line, beside the button that
     * charges it; the odds on the title line, above everything</b>. Section 6 requires the lock warning to be
     * stated plainly before the player commits, and it is — in the mod's danger red, on the line their eye
     * reaches first.
     */
    private void extractHeadline(GuiGraphicsExtractor graphics) {
        int y = AltarLayout.allowanceY();

        if (this.isPurge() && this.curseVerdict().allowed()) {
            int obelisks = this.menu.room().steps(ComponentRole.WARDING_OBELISK);
            // The configured chance, not the shipped default. AeConfig is a SERVER config and so is synced
            // to this client -- a panel quoting the default at a server that had retuned it would be telling
            // the player odds nobody was ever going to roll, which is the failure mode section 6's warning
            // requirement exists to prevent.
            //
            // And the whole outcome vanishes from the line when the server has turned it off, rather than
            // reading "0%": a warning about something that cannot happen trains players to ignore warnings.
            Component odds = AeConfig.permanentCurseLock()
                ? Component.translatable("gui.aetherial.altar.curse_odds",
                    String.valueOf(RitualRisk.successPercent(CurseRemoval.failureChance(obelisks))),
                    CurseRemoval.warningPercent(
                        CurseRemoval.lockChance(obelisks, AeConfig.curseLockChance())))
                : Component.translatable("gui.aetherial.altar.ritual_odds",
                    String.valueOf(RitualRisk.successPercent(CurseRemoval.failureChance(obelisks))));

            this.extractFigure(graphics, odds, y,
                AeConfig.permanentCurseLock() ? 0xFF000000 | AeColours.DANGER : 0xFF000000 | AeColours.AETHERIAL);
            return;
        }

        if (this.isRitual() && this.ritualVerdict().allowed()) {
            double chance = AeOverCapExtraction.failureChance(
                this.menu.room(), this.menu.chosen(this.selection));
            this.extractFigure(graphics, Component.translatable("gui.aetherial.altar.ritual_odds",
                String.valueOf(RitualRisk.successPercent(chance))), y, 0xFF000000 | AeColours.AETHERIAL);
            return;
        }

        this.extractFigure(graphics, Component.translatable("gui.aetherial.altar.per_ritual",
            String.valueOf(AeExtraction.allowance(this.menu.room()))), y, TEXT_ABSENT);
    }

    /**
     * A price in experience points, written as what it costs <b>this</b> player in levels.
     *
     * <p><b>Display only — the charge is still points</b>, and the two are not in tension. Section 5 charges
     * points so that the altar's price is the same wherever a player sits on the curve; this says what that
     * flat price means to the player reading it, which is a smaller number the further along they are. The
     * balance decision stays, and becomes legible instead of invisible.
     *
     * <p>A cost too small to drop a level reads {@code <1} rather than {@code 0}. Zero is a lie about a price
     * that is genuinely being charged, and it is the same mistake the lock warning's bands exist to avoid —
     * a figure that rounds a real cost away teaches players to stop reading figures.
     */
    private Component levelPrice(int pointCost) {
        if (this.player.hasInfiniteMaterials()) return Component.literal("0");
        int have = AePurse.reading(this.player).experiencePoints();
        int levels = have >= pointCost
            ? ExperiencePoints.levelsToSpend(have, pointCost)
            : ExperiencePoints.levelRequiredFor(pointCost);
        return asLevels(levels);
    }

    /**
     * The same, for essence — and this one is arguably the more necessary of the two.
     *
     * <p>{@code EssenceLevels}' own first sentence is that essence is <b>read, spent and lost in levels</b>:
     * the HUD tank shows a level and so does the room page. A price quoted in points was therefore the one
     * figure on this screen in a unit the player never meets anywhere else, which is worse than the experience
     * case it was copied from.
     */
    private Component essencePrice(int pointCost) {
        if (this.player.hasInfiniteMaterials()) return Component.literal("0");
        int have = AePurse.reading(this.player).essence();
        int levels = have >= pointCost
            ? EssenceLevels.levelsToSpend(have, pointCost)
            : EssenceLevels.levelRequiredFor(pointCost);
        return asLevels(levels);
    }

    /**
     * A level count, or {@code <1} when a real price is too small to move the bar a whole level.
     *
     * <p>Zero is a lie about a price that is genuinely being charged, and it is the same mistake the lock
     * warning's bands exist to avoid: a figure that rounds a real cost away teaches players to stop reading
     * figures. Shared by both currencies so they cannot disagree about how to say it.
     */
    private Component asLevels(int levels) {
        return levels > 0
            ? Component.literal(String.valueOf(levels))
            : Component.translatable("gui.aetherial.altar.under_a_level");
    }

    private Component creativePrice() {
        return Component.translatable("gui.aetherial.altar.creative_free");
    }

    /** Draws one figure with its right edge on {@link #FIGURE_RIGHT}, whatever its width. */
    private void extractFigure(GuiGraphicsExtractor graphics, Component figure, int y, int colour) {
        graphics.text(this.font, figure, FIGURE_RIGHT - this.font.width(figure), y, colour);
    }

    /** Draws a short ellipsis when dynamic text would collide with a neighbouring label or leave its inset. */
    private String fitText(String text, int width) {
        if (this.font.width(text) <= width) return text;
        String ellipsis = "…";
        int textWidth = Math.max(0, width - this.font.width(ellipsis));
        return this.font.plainSubstrByWidth(text, textWidth) + ellipsis;
    }

    private void extractActionText(GuiGraphicsExtractor graphics, Component text, int y, int colour) {
        graphics.text(this.font, this.fitText(text.getString(), AltarLayout.actionTextWidth()),
            AltarLayout.LEFT_MARGIN, y, colour);
    }
}
