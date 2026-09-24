package aetherial.client.screen;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Portable, paginated reference. The altar tab uses the same chapter text. */
public final class GuideScreen extends Screen {
    private static final int WIDTH = 304;
    private static final int HEIGHT = 200;
    private static final int INDEX_WIDTH = 105;
    private static final int BODY_X = 121;
    private static final int BODY_WIDTH = WIDTH - BODY_X - 8;
    private static final int BODY_TOP = 35;
    private static final int LINES_PER_PAGE = 13;

    private int chapter;
    private int page;
    private int left;
    private int top;

    public GuideScreen() {
        super(GuideContent.label("title"));
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        this.addRenderableWidget(new ArcaneButton(this.left + BODY_X, this.top + HEIGHT - 25,
            19, 17, Component.literal("<"), button -> this.turn(-1), () -> false));
        this.addRenderableWidget(new ArcaneButton(this.left + BODY_X + 22, this.top + HEIGHT - 25,
            19, 17, Component.literal(">"), button -> this.turn(1), () -> false));
        this.addRenderableWidget(new ArcaneButton(this.left + WIDTH - 91, this.top + HEIGHT - 25,
            83, 17, GuideContent.label("catalogue"), button ->
                this.minecraft.gui.pushScreenLayer(new EnchantmentLookupScreen(ItemStack.EMPTY)), () -> false));
    }

    private List<FormattedCharSequence> lines(int chapter) {
        return this.font.split(GuideContent.body(chapter), BODY_WIDTH);
    }

    private int pages(int chapter) {
        return Math.max(1, (this.lines(chapter).size() + LINES_PER_PAGE - 1) / LINES_PER_PAGE);
    }

    private void turn(int direction) {
        int next = this.page + direction;
        if (next >= 0 && next < this.pages(this.chapter)) {
            this.page = next;
            return;
        }
        this.chapter = Math.floorMod(this.chapter + direction, GuideContent.count());
        this.page = direction < 0 ? this.pages(this.chapter) - 1 : 0;
    }

    private int chapterAt(double x, double y) {
        int localX = (int) x - this.left - 8;
        int localY = (int) y - this.top - BODY_TOP;
        if (localX < 0 || localX >= INDEX_WIDTH || localY < 0) return -1;
        int index = localY / 12;
        return index < GuideContent.count() ? index : -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int selected = this.chapterAt(event.x(), event.y());
        if (selected >= 0) {
            this.chapter = selected;
            this.page = 0;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xF0161027, 0xF0080714);
        graphics.fill(this.left, this.top, this.left + WIDTH, this.top + HEIGHT, 0xFF171326);
        graphics.horizontalLine(this.left, this.left + WIDTH - 1, this.top, 0xFFB892CB);
        graphics.verticalLine(this.left, this.top, this.top + HEIGHT - 1, 0xFF745589);
        graphics.horizontalLine(this.left, this.left + WIDTH - 1, this.top + HEIGHT - 1, 0xFF745589);
        graphics.verticalLine(this.left + WIDTH - 1, this.top, this.top + HEIGHT - 1, 0xFFB892CB);
        graphics.fill(this.left + BODY_X - 4, this.top + BODY_TOP - 3,
            this.left + WIDTH - 5, this.top + HEIGHT - 30, 0xFF100D20);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        graphics.text(this.font, this.title, this.left + 8, this.top + 10, 0xFFE9C696);
        graphics.text(this.font, GuideContent.title(this.chapter), this.left + BODY_X,
            this.top + 12, 0xFFE9DDF7);
        for (int index = 0; index < GuideContent.count(); index++) {
            int y = this.top + BODY_TOP + index * 12;
            if (index == this.chapter) {
                graphics.fill(this.left + 6, y - 2, this.left + INDEX_WIDTH + 9, y + 10, 0xFF3B2A5C);
            }
            graphics.text(this.font, GuideContent.title(index), this.left + 9, y,
                index == this.chapter ? 0xFFFFD494 : 0xFFB9A9CC);
        }
        List<FormattedCharSequence> lines = this.lines(this.chapter);
        int first = this.page * LINES_PER_PAGE;
        for (int line = first; line < Math.min(lines.size(), first + LINES_PER_PAGE); line++) {
            graphics.text(this.font, lines.get(line), this.left + BODY_X,
                this.top + BODY_TOP + (line - first) * 10, 0xFFE9DDF7, false);
        }
        graphics.text(this.font, GuideContent.label("page", this.page + 1, this.pages(this.chapter)),
            this.left + BODY_X + 45, this.top + HEIGHT - 20, 0xFFB9A9CC);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
