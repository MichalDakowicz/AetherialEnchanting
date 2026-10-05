package aetherial.enchant;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Mule;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/** Applies rider Frost Walker at the mount's feet, retaining the vanilla datapack effect and predicates. */
public final class AeMountedFrostWalker {
    private AeMountedFrostWalker() {}

    public static void onChangedBlock(ServerLevel level, LivingEntity mount) {
        if (!(mount instanceof Horse || mount instanceof Donkey || mount instanceof Mule)
                || !(mount.getControllingPassenger() instanceof Player rider)) {
            return;
        }
        ItemStack boots = rider.getItemBySlot(EquipmentSlot.FEET);
        var frostWalker = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.FROST_WALKER);
        int enchantmentLevel = EnchantmentHelper.getItemEnchantmentLevel(frostWalker, boots);
        if (enchantmentLevel <= 0) {
            return;
        }

        // The rider is a passenger and therefore fails vanilla Frost Walker's vehicle predicate. Using the
        // mount as the effect subject fixes that without temporarily changing either entity's position or
        // copying every boot enchantment onto the horse. Ownership stays with the actual enchanted boots.
        frostWalker.value().runLocationChangedEffects(level, enchantmentLevel,
            new EnchantedItemInUse(boots, EquipmentSlot.FEET, rider), mount);
    }
}
