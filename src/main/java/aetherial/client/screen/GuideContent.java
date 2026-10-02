package aetherial.client.screen;

import java.util.List;
import net.minecraft.network.chat.Component;

/** Translation-backed chapters shared by the book and the altar's guide tab. */
public final class GuideContent {
    private static final List<String> CHAPTERS = List.of(
        "start", "room", "components", "books", "extraction", "repair", "inscription", "essence",
        "integrity", "curses", "recipes", "enchantments", "runes", "artifacts", "artifact_finds");

    private GuideContent() {}

    public static int count() {
        return CHAPTERS.size();
    }

    public static Component title(int chapter) {
        return Component.translatable("gui.aetherial.guide." + CHAPTERS.get(chapter));
    }

    public static Component body(int chapter) {
        return Component.translatable("gui.aetherial.guide." + CHAPTERS.get(chapter) + ".body");
    }

    public static Component label(String name, Object... args) {
        return Component.translatable("gui.aetherial.guide." + name, args);
    }
}
