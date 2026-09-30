package aetherial.enchant;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Both glide physics and attached rockets read the worn, usable wings rather than inventory enchantments. */
public final class AeWindbreaker {
    private AeWindbreaker() {}

    public static double multiplier(LivingEntity wearer) {
        if (wearer == null || !wearer.isFallFlying()) return 1;
        ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        if ((!chest.is(Items.ELYTRA) && !AePhantomMantle.canGlide(chest))
                || !LivingEntity.canGlideUsing(chest, EquipmentSlot.CHEST)) return 1;
        int level = AeEnchantmentLevels.of(wearer.level(), chest, AeEnchantments.WINDBREAKER);
        return 1 + 0.2 * Math.clamp(level, 0, 3);
    }
}
