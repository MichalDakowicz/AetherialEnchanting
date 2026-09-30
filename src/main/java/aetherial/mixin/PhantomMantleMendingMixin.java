package aetherial.mixin;

import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import aetherial.enchant.AePhantomMantle;
import aetherial.enchant.AeFragility;
import aetherial.registry.AeDataComponents;

@Mixin(ExperienceOrb.class)
public abstract class PhantomMantleMendingMixin {
    @Shadow
    private int repairPlayerItems(ServerPlayer player, int amount) {
        throw new AssertionError();
    }

    @Inject(method = "repairPlayerItems", at = @At("HEAD"), cancellable = true)
    private void aetherial$repairBothPools(ServerPlayer player, int amount, CallbackInfoReturnable<Integer> result) {
        // Vanilla excludes a fully repaired chestplate from the Mending draw even when its bonded wings are
        // damaged. Use the same selection once, with the wings included, so each orb still picks one item.
        Optional<EnchantedItemInUse> selected = EnchantmentHelper.getRandomItemWith(
            EnchantmentEffectComponents.REPAIR_WITH_XP, player,
            stack -> !AeFragility.has(stack) && (stack.isDamaged() || stack.has(AeDataComponents.PHANTOM_GLIDER_WEAR)
                && AePhantomMantle.needsRepair(stack)));
        if (selected.isEmpty()) {
            result.setReturnValue(amount);
            return;
        }
        ItemStack stack = selected.get().itemStack();
        int budget = EnchantmentHelper.modifyDurabilityToRepairFromXp(player.level(), stack,
            (int) (amount * stack.getXpRepairRatio()));
        int repaired;
        if (stack.has(AeDataComponents.PHANTOM_GLIDER_WEAR)) {
            int armorNeed = stack.getDamageValue();
            int wingNeed = AePhantomMantle.wear(stack);
            int armorShare = armorNeed > 0 && wingNeed > 0 ? (budget + 1) / 2 : budget;
            int wingShare = armorNeed > 0 && wingNeed > 0 ? budget / 2 : budget;
            int armor = Math.min(armorNeed, armorShare);
            int wings = AePhantomMantle.repair(stack, wingShare);
            int spare = budget - armor - wings;
            if (spare > 0) {
                armor += Math.min(armorNeed - armor, spare);
                spare = budget - armor - wings;
                if (spare > 0) wings += AePhantomMantle.repair(stack, spare);
            }
            stack.setDamageValue(armorNeed - armor);
            repaired = armor + wings;
        } else {
            repaired = Math.min(budget, stack.getDamageValue());
            stack.setDamageValue(stack.getDamageValue() - repaired);
        }
        if (repaired > 0) {
            int remaining = amount - repaired * amount / budget;
            result.setReturnValue(remaining > 0 ? this.repairPlayerItems(player, remaining) : 0);
        } else {
            result.setReturnValue(0);
        }
    }
}
