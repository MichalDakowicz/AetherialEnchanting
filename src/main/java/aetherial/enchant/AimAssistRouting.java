package aetherial.enchant;

import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import aetherial.enchant.AimAssistPathfinder.Cell;

/** Uses current block collision shapes to choose a fresh waypoint on every arrow tick. */
public final class AimAssistRouting {
    private AimAssistRouting() {}

    public static Vec3 waypoint(ServerLevel level, AbstractArrow arrow, Vec3 target) {
        Vec3 here = arrow.position();
        if (clear(level, arrow, here, target)) {
            return target;
        }

        Cell start = cell(here);
        Cell goal = cell(target);
        AABB arrowBox = arrow.getBoundingBox();
        List<Cell> path = AimAssistPathfinder.route(start, goal, candidate -> {
            Vec3 center = center(candidate);
            // A ray alone can squeeze through a solid corner that the arrow's hitbox cannot occupy.
            AABB space = arrowBox.move(center.subtract(here));
            return level.noBlockCollision(arrow, space) && level.noBorderCollision(arrow, space);
        });
        for (int index = path.size() - 1; index > 0; index--) {
            Vec3 candidate = center(path.get(index));
            if (clear(level, arrow, here, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    public static boolean clear(ServerLevel level, AbstractArrow arrow, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, arrow)).getType() == HitResult.Type.MISS;
    }

    private static Cell cell(Vec3 position) {
        return new Cell((int)Math.floor(position.x), (int)Math.floor(position.y),
            (int)Math.floor(position.z));
    }

    private static Vec3 center(Cell cell) {
        return new Vec3(cell.x() + 0.5, cell.y() + 0.5, cell.z() + 0.5);
    }
}
