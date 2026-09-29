package aetherial.enchant;

import net.minecraft.world.entity.LivingEntity;

/** Target state carried by each fired arrow, including through its synced entity data. */
public interface AeAimAssistArrow {
    void aetherial$lockTarget(LivingEntity target, int level);

    int aetherial$targetId();
}
