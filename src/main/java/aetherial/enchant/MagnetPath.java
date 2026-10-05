package aetherial.enchant;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Collision and loaded-chunk adapter for Magnet's bounded spatial route. */
public final class MagnetPath {
    private static final int MAX_VISITED = 1200;

    private MagnetPath() {}

    public static List<BlockPos> route(ServerLevel level, Entity entity, Vec3 destination, int range) {
        BlockPos start = entity.blockPosition();
        BlockPos goal = BlockPos.containing(destination);
        if (!level.hasChunkAt(start) || !level.hasChunkAt(goal)) return List.of();
        return MagnetRoute.find(cell(start), cell(goal), Math.min(20, range + 4), MAX_VISITED,
            next -> passable(level, entity, new BlockPos(next.x(), next.y(), next.z())))
            .stream().map(next -> new BlockPos(next.x(), next.y(), next.z())).toList();
    }

    public static Vec3 waypoint(BlockPos cell) {
        return Vec3.atBottomCenterOf(cell).add(0.0, 0.15, 0.0);
    }

    private static MagnetRoute.Cell cell(BlockPos pos) {
        return new MagnetRoute.Cell(pos.getX(), pos.getY(), pos.getZ());
    }

    private static boolean passable(ServerLevel level, Entity entity, BlockPos cell) {
        if (!level.hasChunkAt(cell)) return false;
        AABB box = entity.getBoundingBox().move(waypoint(cell).subtract(entity.position()));
        // Real Entity.move still checks every collision. Ignoring entities in this search permits a final
        // waypoint at the wearer's feet without treating the collecting player as an impassable wall.
        return level.noBlockCollision(entity, box, false);
    }
}
