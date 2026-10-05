package aetherial.enchant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Boots prevent ignition from supported fire at the feet, without extinguishing other burns. */
public final class AeEmberwalk {
    private AeEmberwalk() {}

    public static boolean safeContact(Level level, BlockPos fire, Entity entity) {
        if (!(entity instanceof LivingEntity wearer)
                || AeEnchantmentLevels.of(level, wearer.getItemBySlot(EquipmentSlot.FEET), AeEnchantments.EMBERWALK) == 0
                || fire.getY() > entity.getBoundingBox().minY + 0.1) return false;
        BlockPos floor = fire.below();
        return level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP);
    }
}
