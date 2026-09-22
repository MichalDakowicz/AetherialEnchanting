package aetherial.client.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import aetherial.enchant.AeEnchantmentInspection;
import aetherial.enchant.AeBacklashRoll;
import aetherial.enchant.AeCeilings;
import aetherial.enchant.BacklashAction;

/**
 * A read-only catalogue, optionally scoped to the item that was hovered when it opened.
 *
 * <p>The item is a snapshot, so another player's container updates cannot silently change the meaning of the
 * page under the reader. Nothing grants integrity or rolls dice here. Books use the crafting read deliberately:
 * their stored enchantments are precisely what the reader wants, though the book itself never uses them.
 *
 * <p>List and detail are separate pages so both remain readable at vanilla's minimum 320 by 240 GUI size.
 * ScrollableLayout supplies clipping and keyboard navigation for long names, descriptions and modded rosters.
 */
public final class EnchantmentLookupScreen extends Screen {
    private final ItemStack inspected;
    private final ItemEnchantments itemEnchantments;
    private final List<AbstractWidget> contentWidgets = new ArrayList<>();
    private boolean itemOnly;
    private String query = "";
    private Holder<Enchantment> selected;
    private int level = 1;
    private int left;
    private int panelWidth;

    public EnchantmentLookupScreen(ItemStack inspected) {
        super(tr("title"));
        this.inspected = inspected.copy();
        this.itemOnly = !inspected.isEmpty();
        this.itemEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(this.inspected);
    }

    @Override
    protected void init() {
        this.contentWidgets.clear();
        this.panelWidth = Math.min(440, this.width - 24);
        this.left = (this.width - this.panelWidth) / 2;
        if (this.selected == null) {
            EditBox search = this.addRenderableWidget(new EditBox(this.font, this.left, 30,
                this.panelWidth, 20, tr("search")));
            search.setMaxLength(160);
            search.setHint(tr("search"));
            search.setValue(this.query);
            search.setResponder(value -> {
                this.query = value;
                this.populate();
            });
            this.addRenderableWidget(new ArcaneButton(this.left, this.height - 28,
                this.panelWidth / 2 - 4, 20, tr(this.itemOnly ? "item_filter" : "all"), button -> {
                this.itemOnly = !this.itemOnly;
                button.setMessage(tr(this.itemOnly ? "item_filter" : "all"));
                this.populate();
            }, () -> this.itemOnly)).active = !this.inspected.isEmpty();
        } else {
            this.addRenderableWidget(new ArcaneButton(this.left, this.height - 28,
                this.panelWidth / 2 - 4, 20, tr("back"), button -> {
                this.selected = null;
                this.rebuildWidgets();
            }, () -> false));
            int max = Math.max(AeCeilings.ceilingFor(this.minecraft.level.registryAccess(), this.selected),
                this.itemEnchantments.getLevel(this.selected));
            this.addRenderableWidget(new ArcaneButton(this.left, 30, 60, 20, tr("lower"),
                button -> this.changeLevel(-1), () -> false)).active = this.level > 1;
            this.addRenderableWidget(new ArcaneButton(this.left + this.panelWidth - 60, 30, 60, 20,
                tr("higher"), button -> this.changeLevel(1), () -> false)).active = this.level < max;
        }
        this.addRenderableWidget(new ArcaneButton(this.left + this.panelWidth / 2 + 4,
            this.height - 28, this.panelWidth / 2 - 4, 20,
            Component.translatable("gui.done"), button -> this.onClose(), () -> false));
        this.populate();
    }

    /**
     * Nothing is focused when the page opens, and the search box least of all.
     *
     * <p>The shortcut key would otherwise land in it. GLFW delivers the character callback immediately after
     * the key callback, so a screen opened from {@code ScreenEvent.KeyPressed.Pre} is already the current
     * screen by the time {@code k} arrives as text — a focused {@link EditBox} swallows it and the reader
     * starts on a search for their own shortcut. Suppressing the character instead would be the wrong half of
     * the fix: rebinding the lookup to any printable key brings the bug straight back.
     *
     * <p>{@code Screen.init} calls this on every build, so the override has to be here rather than a deleted
     * call — vanilla tab-focuses the first widget whenever the last input was a keyboard, which is exactly
     * how this page is opened. Tab still reaches the search box; nothing types into it unasked.
     */
    @Override
    protected void setInitialFocus() {}

    private void changeLevel(int delta) {
        this.level += delta;
        this.rebuildWidgets();
    }

    private void populate() {
        this.contentWidgets.forEach(this::removeWidget);
        this.contentWidgets.clear();
        LinearLayout content = LinearLayout.vertical().spacing(6);
        int textWidth = this.panelWidth - 16;
        if (this.selected == null) {
            if (this.itemOnly) {
                this.text(content, tr("item", this.inspected.getHoverName()), textWidth);
            }
            int count = 0;
            var visible = AeEnchantmentInspection.entries(this.minecraft.level.registryAccess(), this.inspected, this.itemOnly)
                .stream().sorted(Comparator.comparing((Holder<Enchantment> holder) -> holder.value().description().getString(),
                    String.CASE_INSENSITIVE_ORDER).thenComparing(EnchantmentLookupScreen::id)).toList();
            for (Holder<Enchantment> enchantment : visible) {
                if (!LookupSearch.matches(this.query, enchantment.value().description().getString(), id(enchantment))) {
                    continue;
                }
                int onItem = this.itemEnchantments.getLevel(enchantment);
                Component label = this.itemOnly ? Enchantment.getFullname(enchantment, onItem)
                    : enchantment.value().description();
                content.addChild(new ArcaneButton(0, 0, textWidth, 20, label, button -> {
                    this.selected = enchantment;
                    this.level = this.itemOnly ? onItem : 1;
                    this.rebuildWidgets();
                }, () -> false));
                count++;
            }
            if (count == 0) {
                this.text(content, tr(this.itemOnly && this.itemEnchantments.isEmpty() ? "unenchanted" : "empty"), textWidth);
            }
        } else {
            for (Component line : LookupDescription.lines(this.minecraft.level.registryAccess(), this.selected,
                    this.level, this.inspected)) {
                this.text(content, line, textWidth);
            }
            // Report combined odds per action, not one product across mutually exclusive uses of an item.
            if (!this.inspected.isEmpty()) {
                this.text(content, tr("snapshot", this.inspected.getHoverName()), textWidth);
                if (this.inspected.has(DataComponents.STORED_ENCHANTMENTS)) {
                    this.text(content, tr("book"), textWidth);
                } else {
                    boolean dangerous = false;
                    for (BacklashAction action : BacklashAction.values()) {
                        double chance = AeBacklashRoll.chanceFor(this.minecraft.level.registryAccess(), this.inspected, action);
                        if (chance > 0) {
                            dangerous = true;
                            this.text(content, tr("item_chance", tr("action." + action.name().toLowerCase(Locale.ROOT)),
                                LookupDescription.percent(chance)), textWidth);
                        }
                    }
                    if (!dangerous) {
                        this.text(content, tr("item_safe"), textWidth);
                    }
                }
            }
        }
        ScrollableLayout scroll = new ScrollableLayout(this.minecraft, content, Math.max(20, this.height - 94),
            ScrollableLayout.ReserveStrategy.RIGHT);
        scroll.arrangeElements();
        scroll.setPosition(this.left, 58);
        scroll.visitWidgets(widget -> {
            this.addRenderableWidget(widget);
            this.contentWidgets.add(widget);
        });
    }

    private void text(LinearLayout content, Component text, int width) {
        content.addChild(new MultiLineTextWidget(text, this.font).setMaxWidth(width).setCentered(false));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xF0161027, 0xF0080714);
        int edge = this.left - 8;
        int right = this.left + this.panelWidth + 8;
        graphics.fill(edge, 6, right, this.height - 5, 0xFF151122);
        graphics.horizontalLine(edge, right - 1, 6, 0xFFAE8B68);
        graphics.verticalLine(edge, 6, this.height - 6, 0xFF745589);
        graphics.horizontalLine(edge, right - 1, this.height - 6, 0xFF745589);
        graphics.verticalLine(right - 1, 6, this.height - 6, 0xFFAE8B68);
        graphics.fill(this.left - 2, 54, this.left + this.panelWidth + 2,
            this.height - 33, 0xFF0D0B1A);
        graphics.horizontalLine(this.left - 2, this.left + this.panelWidth + 1, 54, 0xFF785498);
        graphics.centeredText(this.font, this.title, this.width / 2, 12, 0xFFE9C696);
        if (this.selected != null) {
            graphics.centeredText(this.font, tr("level", this.level), this.width / 2, 36, 0xFFFFFFFF);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    static String id(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().orElseThrow().identifier().toString();
    }

    static Component tr(String key, Object... args) {
        return Component.translatable("gui.aetherial.lookup." + key, args);
    }
}
