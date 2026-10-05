package aetherial.enchant;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;

/** Limits wearer-origin vibrations to half the ordinary sensor or Warden listening radius. */
public final class AeSilentStep {
    private AeSilentStep() {}

    public static boolean beyondHearingRange(VibrationSystem system, ServerLevel level,
                                              GameEvent.Context context, Vec3 sourcePosition) {
        if (!(system instanceof SculkSensorBlockEntity) && !(system instanceof Warden)) {
            return false;
        }
        if (!(context.sourceEntity() instanceof LivingEntity wearer)) {
            return false;
        }
        ItemStack boots = wearer.getItemBySlot(EquipmentSlot.FEET);
        if (boots.isEmpty()) {
            return false;
        }
        Holder<Enchantment> silentStep = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.SILENT_STEP);
        if (boots.getEnchantmentLevel(silentStep) <= 0) {
            return false;
        }

        VibrationSystem.User user = system.getVibrationUser();
        double permittedRadius = user.getListenerRadius() * 0.5;
        // Filtering at the listener leaves other game-event consumers untouched. Altering the event's
        // notification radius would also silence unrelated listeners and interfere with Lightfoot's
        // separate sensor-only movement suppression.
        return user.getPositionSource().getPosition(level)
            .map(listener -> sourcePosition.distanceToSqr(listener) > permittedRadius * permittedRadius)
            .orElse(false);
    }
}
