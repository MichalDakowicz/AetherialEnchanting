package aetherial.enchant;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Brush cadence and the one-draw rare upgrade rule without game dependencies. */
public final class CuratorRules {
    private CuratorRules() {}

    public static int strokeInterval(int level) {
        return switch (level) {
            case 1 -> 8;
            case 2 -> 6;
            case 3 -> 5;
            default -> 10;
        };
    }

    public static int strokeOffset(int level) {
        return strokeInterval(level) / 2;
    }

    public static double rareRerollChance(int level) {
        return switch (level) {
            case 1 -> 0.25;
            case 2 -> 0.50;
            case 3 -> 0.75;
            default -> 0.0;
        };
    }

    public static <T> List<T> preferRare(List<T> first, Supplier<List<T>> drawAgain,
                                          Predicate<T> isRare, int level, double roll) {
        if (first.stream().anyMatch(isRare) || roll >= rareRerollChance(level)) return first;
        List<T> second = drawAgain.get();
        return second.stream().anyMatch(isRare) ? second : first;
    }
}
