package aetherial.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;

import aetherial.enchant.AeShepherd;

@Mixin(ShearsItem.class)
public abstract class ShearsShepherdMixin {
    @WrapMethod(method = "interactLivingEntity")
    private InteractionResult aetherial$shepherdShear(ItemStack shears, Player player, LivingEntity target,
                                                       InteractionHand hand, Operation<InteractionResult> original) {
        int level = AeShepherd.level(player, shears, target);
        if (level == 0 || !(player.level() instanceof ServerLevel serverLevel)) {
            return original.call(shears, player, target, hand);
        }

        // Roll once for the player's click, before vanilla changes the first sheep or spends the first wear.
        // A fizzle must leave every sheep untouched; rolling per neighbor would turn one click into several
        // unrelated integrity charges and make radius itself a hidden backlash multiplier.
        if (AeShepherd.backlash(player, shears, serverLevel)) {
            return InteractionResult.SUCCESS_SERVER;
        }

        InteractionResult result = original.call(shears, player, target, hand);
        if (result.consumesAction() && target instanceof Sheep sheep && sheep.isSheared()) {
            AeShepherd.afterPrimary(player, shears, sheep, hand, serverLevel, level);
        }
        return result;
    }
}
