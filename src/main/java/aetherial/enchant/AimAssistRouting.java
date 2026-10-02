package aetherial.enchant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Guidance only steers through clear flight; blocks keep normal collision authority. */
public final class AimAssistRouting {
    private AimAssistRouting() {}

    public static boolean clear(ServerLevel level, AbstractArrow arrow, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, arrow)).getType() == HitResult.Type.MISS;
    }

}
