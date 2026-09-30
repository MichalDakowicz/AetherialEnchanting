package aetherial.enchant;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Which blocks Furrow tills around the one that was clicked.
 *
 * <p>A square, flat on the clicked block's layer, whose side is <b>the level plus one</b>: 2x2, 3x3 and 4x4 for
 * levels I to III (Cellar {@code 18c015e0}, changed from 3x3 / 5x5 / 9x9 by the user on 2026-09-30 — the wider
 * squares were dropped once the wear was decided, because a 9x9 at one durability per block is 81 wear for a
 * click). Game-free and unit-tested, per the workspace rule: every edge of this is a rule somebody will want to
 * move.
 *
 * <h2>An even square has no middle, so the click has to say which way it leans</h2>
 *
 * <p>A 3x3 is centred on the clicked block and needs nothing else. A 2x2 and a 4x4 cannot be, and the
 * alternatives to using the click were all worse: a fixed corner ignores where the player is standing, so half
 * the time the square would grow away from them into ground they were not looking at, and the player's facing
 * makes the shape swing with a turn of the head. The crosshair is already the player's own statement of where
 * they mean, so an even square extends toward the half of the clicked block that the crosshair is over. That is
 * one boolean per axis, and the caller derives it from the hit location.
 *
 * <p>The clicked block is always inside the square, and it is always the first cell returned. A 2x2 is that block
 * plus the three toward the crosshair; a 4x4 is that block in the middle four of sixteen.
 *
 * <h2>Nearest first, because the hoe can run out part-way</h2>
 *
 * <p>Wear is one point per block actually tilled, so a hoe with a little life left gives up in the middle of the
 * square. Returning the cells nearest the click first means the blocks that survive are the ones the player
 * aimed at rather than an arbitrary edge. The order is total — distance, then x, then z — so the same click
 * always tills the same blocks in the same order, which is also what makes the gametest able to say which ones a
 * dying hoe reached.
 */
public final class FurrowArea {
    /** The highest level that widens the square; a datapack level past it is treated as this one. */
    public static final int MAX_LEVEL = 3;

    /** One cell of the square, as an offset from the clicked block. Not a {@code BlockPos}: this class is game-free. */
    public record Offset(int dx, int dz) {
        int distanceSquared() {
            return this.dx * this.dx + this.dz * this.dz;
        }
    }

    private static final Comparator<Offset> NEAREST_FIRST = Comparator
        .comparingInt(Offset::distanceSquared)
        .thenComparingInt(Offset::dx)
        .thenComparingInt(Offset::dz);

    private FurrowArea() {}

    /**
     * How wide the square is at this level: two, three, then four.
     *
     * <p>Zero at level zero rather than a floor, because an enchantment that is not on the tool must till
     * nothing beyond the click. The level is clamped before one is added to it, so a datapack-granted level
     * near {@code Integer.MAX_VALUE} cannot overflow into a negative side — the same trap
     * {@link UtilityPowers#veinLimit} documents, and for the same reason it is not left to chance.
     */
    public static int side(int level) {
        if (level <= 0) {
            return 0;
        }
        return Math.min(level, MAX_LEVEL) + 1;
    }

    /**
     * The cells to till, nearest the click first, the clicked block itself included.
     *
     * @param towardPositiveX whether the crosshair is on the east half of the clicked block; ignored by an odd
     *                        side, which is centred
     * @param towardPositiveZ whether the crosshair is on the south half of the clicked block
     */
    public static List<Offset> offsets(int level, boolean towardPositiveX, boolean towardPositiveZ) {
        int side = side(level);
        if (side == 0) {
            return List.of();
        }

        int lowX = lowest(side, towardPositiveX);
        int lowZ = lowest(side, towardPositiveZ);

        List<Offset> cells = new ArrayList<>(side * side);
        for (int dx = lowX; dx < lowX + side; dx++) {
            for (int dz = lowZ; dz < lowZ + side; dz++) {
                cells.add(new Offset(dx, dz));
            }
        }
        cells.sort(NEAREST_FIRST);
        return List.copyOf(cells);
    }

    /**
     * The smallest offset on one axis. An odd side reaches equally far both ways; an even one puts the extra
     * block on the side the crosshair is on, so the clicked block sits one in from the far edge.
     */
    private static int lowest(int side, boolean towardPositive) {
        if (side % 2 == 1) {
            return -(side - 1) / 2;
        }
        return towardPositive ? -(side / 2 - 1) : -(side / 2);
    }
}
