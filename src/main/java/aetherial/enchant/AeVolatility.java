package aetherial.enchant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class AeVolatility {
    private AeVolatility() {}

    public static void broken(LivingEntity owner) {
        if (owner == null || !(owner.level() instanceof ServerLevel level)) return;
        // Explosion source is excluded from its entity query. Use no source so the holder pays the same
        // damage as everyone else; NONE preserves blocks and false forbids fire.
        level.explode(null, owner.getX(), owner.getY() + 0.5, owner.getZ(), 1.0F, false,
            Level.ExplosionInteraction.NONE);
    }
}
