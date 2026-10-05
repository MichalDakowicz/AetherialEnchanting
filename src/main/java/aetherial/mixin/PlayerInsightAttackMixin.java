package aetherial.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import aetherial.enchant.AeInsight;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

@Mixin(Player.class)
public class PlayerInsightAttackMixin {
    @WrapOperation(method = "attack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean aetherial$markPrimaryInsightHit(Entity target, DamageSource source, float amount,
                                                     Operation<Boolean> original,
                                                     @Local(ordinal = 0) ItemStack strikingItem) {
        // This single call is the primary melee hit. Sweeps and stab attacks have separate vanilla paths;
        // capturing the local weapon also survives inventory swaps made by damage listeners.
        return AeInsight.duringPrimaryHit((Player) (Object) this, target, source, strikingItem,
            () -> original.call(target, source, amount));
    }
}
