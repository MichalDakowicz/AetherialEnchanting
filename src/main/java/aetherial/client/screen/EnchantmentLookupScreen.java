package aetherial.client.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import aetherial.AeColours;
import aetherial.enchant.AeBacklashRoll;
import aetherial.enchant.AeCeilings;
import aetherial.enchant.AeEnchantmentInspection;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.BacklashAction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.fml.ModList;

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
    private final Map<String, Boolean> collapsedGroups = new HashMap<>();
    private boolean itemOnly;
    private LookupFilters.Category category = LookupFilters.Category.ALL;
    private LookupFilters.Carrier carrier = LookupFilters.Carrier.ALL;
    private LookupFilters.Access access = LookupFilters.Access.ALL;
    private LookupFilters.Origin origin = LookupFilters.Origin.ALL;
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
                // A new search must reveal matches even when their old section was closed.
                this.collapsedGroups.clear();
                this.populate();
            });
            int half = (this.panelWidth - 4) / 2;
            this.addRenderableWidget(new ArcaneButton(this.left, 54, half, 18,
                filterLabel("category", this.category), button -> {
                    this.category = LookupFilters.next(this.category);
                    button.setMessage(filterLabel("category", this.category));
                    this.populate();
                }, () -> this.category != LookupFilters.Category.ALL));
            this.addRenderableWidget(new ArcaneButton(this.left + half + 4, 54, half, 18,
                filterLabel("carrier", this.carrier), button -> {
                    this.carrier = LookupFilters.next(this.carrier);
                    button.setMessage(filterLabel("carrier", this.carrier));
                    this.populate();
                }, () -> this.carrier != LookupFilters.Carrier.ALL));
            this.addRenderableWidget(new ArcaneButton(this.left, 75, half, 18,
                filterLabel("access", this.access), button -> {
                    this.access = LookupFilters.next(this.access);
                    button.setMessage(filterLabel("access", this.access));
                    this.populate();
                }, () -> this.access != LookupFilters.Access.ALL));
            this.addRenderableWidget(new ArcaneButton(this.left + half + 4, 75, half, 18,
                filterLabel("origin", this.origin), button -> {
                    this.origin = LookupFilters.next(this.origin);
                    button.setMessage(filterLabel("origin", this.origin));
                    this.populate();
                }, () -> this.origin != LookupFilters.Origin.ALL));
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
            Map<String, List<Holder<Enchantment>>> groups = new HashMap<>();
            for (Holder<Enchantment> enchantment : AeEnchantmentInspection.entries(
                    this.minecraft.level.registryAccess(), this.inspected, this.itemOnly)) {
                String namespace = enchantment.unwrapKey().orElseThrow().identifier().getNamespace();
                if (LookupSearch.matches(this.query, enchantment.value().description().getString(), id(enchantment))
                        && LookupFilters.matches(this.category, this.carrier, this.access, this.origin, namespace,
                            AeEnchantmentProfile.isAetherial(enchantment), AeEnchantmentProfile.isRune(enchantment),
                            AeEnchantmentProfile.isOrdinaryAccess(enchantment))) {
                    groups.computeIfAbsent(namespace, ignored -> new ArrayList<>()).add(enchantment);
                }
            }
            if (groups.isEmpty()) {
                this.text(content, tr(this.itemOnly && this.itemEnchantments.isEmpty() ? "unenchanted" : "empty"), textWidth);
            } else {
                this.text(content, tr("legend"), textWidth);
                List<String> namespaces = new ArrayList<>(groups.keySet());
                namespaces.sort(Comparator.comparingInt(EnchantmentLookupScreen::groupOrder)
                    .thenComparing(this::modName, String.CASE_INSENSITIVE_ORDER).thenComparing(namespace -> namespace));
                for (String namespace : namespaces) {
                    List<Holder<Enchantment>> entries = groups.get(namespace);
                    entries.sort(Comparator.comparingInt((Holder<Enchantment> holder) ->
                        namespace.equals("minecraft") && this.canOverLevel(holder) ? 0 : 1)
                        .thenComparing(holder -> holder.value().description().getString(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(EnchantmentLookupScreen::id));
                    boolean collapsed = this.collapsedGroups.getOrDefault(namespace, false);
                    Component heading = Component.literal((collapsed ? "▸ " : "▾ ") + this.modName(namespace)
                        + " (" + entries.size() + ")");
                    content.addChild(new LookupButton(textWidth, heading, groupColour(namespace), null,
                        button -> {
                            this.collapsedGroups.put(namespace, !this.collapsedGroups.getOrDefault(namespace, false));
                            this.populate();
                        }));
                    if (collapsed) {
                        continue;
                    }
                    for (Holder<Enchantment> enchantment : entries) {
                        int onItem = this.itemEnchantments.getLevel(enchantment);
                        // The lookup is not an item at level I. Borrow the tooltip's root style without
                        // adding its level numeral, and keep any styles inside another mod's description.
                        Component name = this.itemOnly ? Enchantment.getFullname(enchantment, onItem)
                            : ComponentUtils.mergeStyles(enchantment.value().description().copy(),
                                Enchantment.getFullname(enchantment, 1).getStyle());
                        Role role = Role.of(enchantment);
                        boolean overLevel = this.canOverLevel(enchantment);
                        Component fullLabel = tr("entry_narration", name, tr(role.key),
                            overLevel ? tr("over_level") : tr("normal_levels"));
                        content.addChild(new LookupButton(textWidth, fullLabel, role.colour,
                            tr(role.key).getString(), button -> {
                                this.selected = enchantment;
                                this.level = this.itemOnly ? onItem : 1;
                                this.rebuildWidgets();
                            }, name, overLevel));
                    }
                }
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
        int contentTop = this.selected == null ? 98 : 58;
        ScrollableLayout scroll = new ScrollableLayout(this.minecraft, content,
            Math.max(20, this.height - contentTop - 36),
            ScrollableLayout.ReserveStrategy.RIGHT);
        scroll.arrangeElements();
        scroll.setPosition(this.left, contentTop);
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
        int contentTop = this.selected == null ? 94 : 54;
        graphics.fill(this.left - 2, contentTop, this.left + this.panelWidth + 2,
            this.height - 33, 0xFF0D0B1A);
        graphics.horizontalLine(this.left - 2, this.left + this.panelWidth + 1, contentTop, 0xFF785498);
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

    private static Component filterLabel(String facet, Enum<?> value) {
        return tr("filter_" + facet, tr(facet + "." + value.name().toLowerCase(Locale.ROOT)));
    }

    private boolean canOverLevel(Holder<Enchantment> enchantment) {
        return AeCeilings.ceilingFor(this.minecraft.level.registryAccess(), enchantment)
            > enchantment.value().getMaxLevel();
    }

    private String modName(String namespace) {
        if (namespace.equals("minecraft")) {
            return tr("minecraft").getString();
        }
        return ModList.get().getModContainerById(namespace)
            .map(container -> container.getModInfo().getDisplayName())
            .filter(name -> !name.isBlank()).orElse(namespace);
    }

    private static int groupOrder(String namespace) {
        return namespace.equals("aetherial") ? 0 : namespace.equals("minecraft") ? 1 : 2;
    }

    private static int groupColour(String namespace) {
        return namespace.equals("minecraft") ? 0xFFBFC4CF
            : namespace.equals("aetherial") ? AeColours.opaque(AeColours.AETHERIAL) : 0xFF73D5DC;
    }

    private enum Role {
        CURSE("curse", AeColours.opaque(AeColours.DANGER)),
        TREASURE("treasure", 0xFFE8BC5A),
        REGULAR("regular", 0xFFBFC4CF);

        private final String key;
        private final int colour;

        Role(String key, int colour) {
            this.key = key;
            this.colour = colour;
        }

        private static Role of(Holder<Enchantment> enchantment) {
            return enchantment.is(EnchantmentTags.CURSE) ? CURSE
                : enchantment.is(EnchantmentTags.TREASURE) ? TREASURE : REGULAR;
        }
    }

    /** Text remains present in the button narration even when a narrow screen must clip its visible name. */
    private static final class LookupButton extends Button {
        private final int accent;
        private final String role;
        private final Component name;
        private final boolean overLevel;

        private LookupButton(int width, Component message, int accent, String role, OnPress onPress) {
            this(width, message, accent, role, onPress, message, false);
        }

        private LookupButton(int width, Component message, int accent, String role, OnPress onPress,
                             Component name, boolean overLevel) {
            super(0, 0, width, 20, message, onPress, DEFAULT_NARRATION);
            this.accent = accent;
            this.role = role;
            this.name = name;
            this.overLevel = overLevel;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            int x = this.getX();
            int y = this.getY();
            int right = x + this.getWidth();
            graphics.fill(x, y, right, y + 20, this.isHoveredOrFocused() ? 0xFF423354 : 0xFF241D35);
            graphics.fill(x, y, x + 3, y + 20, this.accent);
            graphics.horizontalLine(x + 3, right - 1, y, 0xFF624B78);
            graphics.horizontalLine(x + 3, right - 1, y + 19, 0xFF473854);
            var font = Minecraft.getInstance().font;
            int nameX = x + (this.role == null ? 9 : this.overLevel ? 21 : 9);
            if (this.overLevel) {
                graphics.text(font, "↑", x + 8, y + 6, AeColours.opaque(AeColours.AETHERIAL));
            }
            int roleWidth = this.role == null ? 0 : font.width(this.role) + 10;
            int available = Math.max(0, right - nameX - roleWidth - 6);
            boolean clipped = font.width(this.name) > available;
            FormattedText shown = clipped
                ? font.substrByWidth(this.name, Math.max(0, available - font.width("…"))) : this.name;
            graphics.text(font, Language.getInstance().getVisualOrder(shown), nameX, y + 6,
                this.role == null ? this.accent : 0xFFFFFFFF);
            if (clipped) {
                graphics.text(font, "…", nameX + font.width(shown), y + 6, 0xFFEDE6F7);
            }
            if (this.role != null) {
                graphics.text(font, this.role, right - roleWidth, y + 6, this.accent);
            }
        }
    }
}
