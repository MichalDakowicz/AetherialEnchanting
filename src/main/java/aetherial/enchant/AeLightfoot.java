package aetherial.enchant;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gameevent.GameEvent;

/** The movement-only exclusions used by Lightfoot's block and vibration hooks. */
public final class AeLightfoot {
    private AeLightfoot() {}

    public static boolean isWearing(Entity entity) {
        if (!(entity instanceof LivingEntity wearer)) return false;
        ItemStack boots = wearer.getItemBySlot(EquipmentSlot.FEET);
        if (boots.isEmpty()) return false;
        Holder<Enchantment> lightfoot = wearer.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.LIGHTFOOT);
        return EnchantmentHelper.getItemEnchantmentLevel(lightfoot, boots) > 0;
    }

    public static boolean silencesMovement(Entity source, Holder<GameEvent> event) {
        return (event.is(GameEvent.STEP) || event.is(GameEvent.HIT_GROUND)) && isWearing(source);
    }
}
