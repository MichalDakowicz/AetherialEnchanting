package aetherial.structure;

/**
 * How much of a component the altar can actually see, as a number between the dimming floor and one.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule and for the same reason
 * {@link StructureCurve} is: section 2 names the dimming factor as one of the two numbers every balance
 * complaint will be about, so it has to be answerable without starting a game. The world is supplied as a
 * {@link Blocking} predicate, which is also what lets a test build a wall out of three lines.
 *
 * <p><b>What counts as obstruction is settled: a full solid cube, and nothing else.</b> Still-open question 12
 * asked whether it should be any non-air block, anything with a collision box, anything opaque, or a full cube;
 * the user chose the last. That is the reading that matches what section 2 is for — it means <b>every
 * decoration is free</b>. A carpet, a torch, a chandelier, a fence, a railing, a chain, a slab, a stair: none of
 * them dims anything. Only a real wall does. Any looser test would punish the detailed building the whole
 * free-placement design exists to encourage, which is the same reason vanilla's bookshelf line-of-sight rule
 * was rejected in the first place.
 *
 * <p>The predicate is the caller's, so this class never learns what a full cube is. That is the seam: the rule
 * above lives in one line of {@code AltarScan}, and the geometry lives here.
 */
public final class Obstruction {
    /**
     * What one wall between a component and the altar costs it, as a multiplier.
     *
     * <p>Provisional — still-open question 11 — and the legible reading of the number is the point: <b>each wall
     * halves what a component contributes</b>, and {@link StructureCurve#MIN_WEIGHT} stops it at a tenth, so a
     * component buried behind four walls still counts for something. Section 2 requires that floor: obstruction
     * dims a component and never disables one, and a rule with no floor is a disabled component wearing a
     * different word.
     *
     * <p>Geometric rather than subtractive so that the floor is approached and never crossed by the arithmetic
     * itself. A flat subtraction per wall would go negative in a thick enough wall and would need a clamp to
     * mean anything, which is a clamp doing the work the curve should be doing.
     */
    public static final double DIM_PER_WALL = 0.5;

    /** What the world looks like to this class: a question about one block, asked by integer position. */
    @FunctionalInterface
    public interface Blocking {
        /** Whether the block at this position obstructs. In the running game: whether it is a full solid cube. */
        boolean at(int x, int y, int z);
    }

    private Obstruction() {}

    /**
     * How clear the line from the altar to a component is, in {@code [MIN_WEIGHT, 1]}.
     *
     * <p>Walks the blocks the straight line between the two centres actually passes through and counts the ones
     * that obstruct. <b>Both endpoints are excluded</b>: the altar does not obstruct itself, and a component
     * that is a full cube — the Brazier and the shelf both may be — must not dim itself to a tenth for the
     * crime of existing. That self-exclusion is the bug this method would otherwise have in every room.
     */
    public static double clearness(int altarX, int altarY, int altarZ,
                                   int componentX, int componentY, int componentZ,
                                   Blocking blocking) {
        return Math.pow(DIM_PER_WALL, wallsBetween(altarX, altarY, altarZ, componentX, componentY, componentZ, blocking));
    }

    /**
     * The same measurement as a plain count, for the in-world tether of section 2 and for diagnostics.
     *
     * <p>Uses the Amanatides–Woo voxel traversal rather than a 3D Bresenham line or fixed-step sampling, and
     * the difference matters here. Bresenham may cut a corner diagonally and slip between two blocks that a
     * player sees as a solid wall; fixed-step sampling misses a wall crossed at a shallow angle unless the step
     * is small enough to be wasteful. This visits <i>every</i> block the segment passes through, so "is there a
     * wall in the way" has the answer a player would give by looking.
     */
    public static int wallsBetween(int altarX, int altarY, int altarZ,
                                   int componentX, int componentY, int componentZ,
                                   Blocking blocking) {
        if (altarX == componentX && altarY == componentY && altarZ == componentZ) {
            return 0;
        }

        // Centre to centre. Corner to corner would make the answer depend on which corner, and a component
        // directly above another would trace the shared face rather than the space between them.
        double originX = altarX + 0.5;
        double originY = altarY + 0.5;
        double originZ = altarZ + 0.5;
        double dirX = (componentX + 0.5) - originX;
        double dirY = (componentY + 0.5) - originY;
        double dirZ = (componentZ + 0.5) - originZ;

        int x = altarX;
        int y = altarY;
        int z = altarZ;

        int stepX = Integer.signum((int) Math.signum(dirX));
        int stepY = Integer.signum((int) Math.signum(dirY));
        int stepZ = Integer.signum((int) Math.signum(dirZ));

        double tDeltaX = dirX == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dirX);
        double tDeltaY = dirY == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dirY);
        double tDeltaZ = dirZ == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dirZ);

        double tMaxX = firstBoundary(originX, dirX, tDeltaX);
        double tMaxY = firstBoundary(originY, dirY, tDeltaY);
        double tMaxZ = firstBoundary(originZ, dirZ, tDeltaZ);

        int walls = 0;

        // The parameter runs 0..1 along the whole segment, so the loop ends when it steps past the component.
        // Bounded by the Chebyshev distance as well, because a degenerate direction must not spin forever --
        // this walks arbitrary player-built rooms and a hang here would be a frozen server, not a wrong number.
        int maxSteps = Math.abs(componentX - altarX) + Math.abs(componentY - altarY) + Math.abs(componentZ - altarZ) + 3;
        for (int taken = 0; taken < maxSteps; taken++) {
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    x += stepX;
                    tMaxX += tDeltaX;
                } else {
                    z += stepZ;
                    tMaxZ += tDeltaZ;
                }
            } else {
                if (tMaxY < tMaxZ) {
                    y += stepY;
                    tMaxY += tDeltaY;
                } else {
                    z += stepZ;
                    tMaxZ += tDeltaZ;
                }
            }

            // The component itself, reached. Excluded, along with the altar we started from.
            if (x == componentX && y == componentY && z == componentZ) {
                break;
            }

            if (blocking.at(x, y, z)) {
                walls++;
            }
        }

        return walls;
    }

    /**
     * How far along the ray the first cell boundary on this axis lies.
     *
     * <p>Measured from a centre, so it is always half a block's worth of the axis' own {@code tDelta} — the ray
     * starts in the middle of the altar's block and reaches the face after half a cell in whichever direction it
     * is going. An axis the ray does not move along never reaches a boundary at all.
     */
    private static double firstBoundary(double origin, double direction, double tDelta) {
        if (direction == 0.0) {
            return Double.POSITIVE_INFINITY;
        }
        double distanceToFace = direction > 0.0
            ? (Math.floor(origin) + 1.0) - origin
            : origin - Math.floor(origin);
        return distanceToFace * tDelta;
    }
}
