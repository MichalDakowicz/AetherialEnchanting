package aetherial.enchant;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Which columns Harvester reaches around the crop that was clicked.
 *
 * <p>A square centred on the click, flat on the crops' own layer: 3x3, 5x5 and 9x9 for levels I to III (Cellar
 * {@code e2f80c91}). <b>The 9x9 is deliberate, not a slip for 7x7.</b> The line skips seven, the user was asked
 * whether that was meant and said so, and the jump is the point: level III is the tier that clears a whole
 * plot in one click, where the first two are a hand's reach. The half-widths are therefore 1, 2 and 4, and they
 * are held in a table rather than computed because no formula gives that sequence without looking like a
 * mistake.
 *
 * <p>Always centred, unlike {@link FurrowArea}, because every side is odd and so a click has a middle.
 * Game-free and unit-tested, per the workspace rule.
 *
 * <p><b>Nearest first, and it matters for the seeds.</b> Harvester composes with Replanter, which pays a seed
 * for every crop it plants back. A player carrying two seeds in front of a 9x9 of ripe wheat can have exactly two
 * crops replanted, and nearest-first makes those the two they clicked beside instead of two at the edge of the
 * plot. The order is total — distance, then x, then z — so the same click always harvests in the same order.
 */
public final class HarvestArea {
    /** The highest level that widens the square; a datapack level past it is treated as this one. */
    public static final int MAX_LEVEL = 3;

    /** How far the square reaches from the click at levels I, II and III: 3x3, 5x5, 9x9. */
    private static final int[] HALF_WIDTH = {1, 2, 4};

    /** One column of the square, as an offset from the clicked one. Not a {@code BlockPos}: this class is game-free. */
    public record Offset(int dx, int dz) {
        int distanceSquared() {
            return this.dx * this.dx + this.dz * this.dz;
        }
    }

    private static final Comparator<Offset> NEAREST_FIRST = Comparator
        .comparingInt(Offset::distanceSquared)
        .thenComparingInt(Offset::dx)
        .thenComparingInt(Offset::dz);

    private HarvestArea() {}

    /**
     * How far the square reaches on each side of the click: one, two, then four.
     *
     * <p>Zero at level zero, so an enchantment that is not on the tool reaches nothing. The level is clamped
     * before it indexes the table, so a datapack-granted level near {@code Integer.MAX_VALUE} cannot read past
     * the end.
     */
    public static int halfWidth(int level) {
        if (level <= 0) {
            return 0;
        }
        return HALF_WIDTH[Math.min(level, MAX_LEVEL) - 1];
    }

    /** The columns to harvest, nearest the click first, the clicked one included. Empty at level zero. */
    public static List<Offset> offsets(int level) {
        int half = halfWidth(level);
        if (half == 0) {
            return List.of();
        }

        int side = half * 2 + 1;
        List<Offset> cells = new ArrayList<>(side * side);
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                cells.add(new Offset(dx, dz));
            }
        }
        cells.sort(NEAREST_FIRST);
        return List.copyOf(cells);
    }
}
