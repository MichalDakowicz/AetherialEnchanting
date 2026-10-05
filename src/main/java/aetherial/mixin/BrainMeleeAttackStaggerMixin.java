package aetherial.mixin;

import aetherial.enchant.AeStagger;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.MeleeAttack;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Extends brain-driven melee cooldown memory without touching movement or target selection. */
@Mixin(MeleeAttack.class)
public abstract class BrainMeleeAttackStaggerMixin {
    @WrapOperation(method = "lambda$create$3", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/ai/behavior/declarative/MemoryAccessor;setWithExpiry(Ljava/lang/Object;J)V"))
    private static void aetherial$staggerBrainMeleeCooldown(MemoryAccessor<?, ?> accessor, Object value,
            long ordinaryTicks, Operation<Void> original, @Local(argsOnly = true) Mob body) {
        original.call(accessor, value, AeStagger.adjustedBrainCooldown(body, ordinaryTicks));
    }
}
