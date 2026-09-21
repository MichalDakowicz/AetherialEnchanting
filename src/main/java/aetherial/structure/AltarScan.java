package aetherial.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import aetherial.registry.AeBlockTags;

/**
 * Reads the room around an altar and turns it into a {@link RoomSurvey}.
 *
 * <p>The one class that touches the world for section 2's structure. Everything it produces is numbers, so the
 * capability gates, the GUI panel and the in-world tethers all work from the survey rather than from the world
 * — which is what lets the whole aggregation be tested without a game.
 *
 * <p><b>Free placement, not a pattern.</b> Every block within {@link #RADIUS} of the altar is considered, in any
 * arrangement. There is no schematic to reproduce, because section 2's stated goal is that players build rooms
 * they designed rather than rooms they copied.
 *
 * <p><b>This must never run per tick, and it is now somebody's job to see that it does not.</b> A cube of
 * {@code (2·RADIUS+1)³} positions, each with a line walk behind it, is not a per-tick cost. Section 2 requires
 * the aggregate to be cached; {@link SurveyCache} is that cache and {@code AltarBlockEntity} holds one, so the
 * intended way to ask this question is to ask the altar rather than to call this directly. <b>Calling it
 * directly is not wrong — it is what the cache does — but a caller doing so from a tick handler is the bug this
 * paragraph has existed to prevent since before there was anywhere to put the answer.</b>
 *
 * <p><b>Components are found by tag, not by block identity.</b> {@code AeBlockTags} carries the reasoning: the
 * cheap tier is made of vanilla's own blocks, which this mod cannot own, so the scan has to be able to ask "is
 * this a component" of a block the mod never registered.
 */
public final class AltarScan {
    /**
     * How far from the altar a component may sit and still count.
     *
     * <p>Provisional — still-open question 10 — and the one number in this class. Eight is a room a player can
     * actually build and stand in rather than a district, and the cost of the scan grows with its cube, which
     * is the practical argument against generosity here: at 8 this is 4,913 positions, at 16 it is 35,937.
     *
     * <p>Measured as a cube rather than a sphere, deliberately. A cube is the shape a player builds a room in,
     * and "inside these walls" is a rule that can be seen; a sphere would make the corners of a square room
     * mysteriously not count.
     */
    public static final int RADIUS = 8;

    private AltarScan() {}

    /**
     * Surveys the room around {@code altar}.
     *
     * <p>Safe on either logical side — it only reads block states — but the result is authoritative state and
     * the server's copy is the one that decides anything.
     */
    public static RoomSurvey survey(LevelReader level, BlockPos altar) {
        RoomSurvey.Builder survey = RoomSurvey.builder();
        Obstruction.Blocking blocking = blockingIn(level);

        for (BlockPos pos : BlockPos.betweenClosed(altar.offset(-RADIUS, -RADIUS, -RADIUS),
                                                   altar.offset(RADIUS, RADIUS, RADIUS))) {
            if (pos.equals(altar)) {
                continue;
            }

            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }

            for (ComponentRole role : ComponentRole.values()) {
                // No break after a match. A datapack may put one block in two roles, and silently letting the
                // first role win would make which one it got depend on the order of an enum -- a rule nobody
                // could discover. Counting for both is at least a rule that can be stated.
                if (state.is(AeBlockTags.of(role))) {
                    survey.add(role, clearnessOf(altar, pos, blocking));
                }
            }
        }

        return survey.build();
    }

    /**
     * How clear the line from the altar to this component is.
     *
     * <p>Measured even for roles that are never dimmed. The survey's builder throws the number away for those,
     * and doing it that way round keeps the scan free of the rule — one place decides what dimming applies to,
     * and it is beside the enum that says so rather than here.
     */
    private static double clearnessOf(BlockPos altar, BlockPos component, Obstruction.Blocking blocking) {
        return Obstruction.clearness(altar.getX(), altar.getY(), altar.getZ(),
                                     component.getX(), component.getY(), component.getZ(),
                                     blocking);
    }

    /**
     * The obstruction test, and the whole of still-open question 12's answer in one expression.
     *
     * <p><b>A full solid cube obstructs; nothing else does.</b> So a carpet, a torch, a chandelier, a fence, a
     * chain, a slab, a stair, a pane of glass — every decorative block a player might put in an enchanting room
     * — is free, and only a real wall dims anything. That was chosen over "any non-air block" and over "anything
     * with a collision box" because section 2's whole purpose is to encourage detailed building, and a rule
     * that taxed decoration would fight it.
     *
     * <p>{@code isCollisionShapeFullBlock} rather than {@code isSolidRender} so the test is about what a wall
     * <i>is</i> rather than about how it draws: a full cube of tinted glass is a wall, and vanilla's own
     * light-blocking rules would disagree.
     */
    private static Obstruction.Blocking blockingIn(LevelReader level) {
        // Allocated once per scan rather than per component. A scan asks this thousands of times.
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        return (x, y, z) -> {
            cursor.set(x, y, z);
            return level.getBlockState(cursor).isCollisionShapeFullBlock(level, cursor);
        };
    }
}
