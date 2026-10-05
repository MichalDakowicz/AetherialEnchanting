package aetherial.mixin;

import aetherial.enchant.AeStagger;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.monster.Phantom;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Holds only the circling countdown before the next swoop, never flight or contact movement. */
@Mixin(targets = "net.minecraft.world.entity.monster.Phantom$PhantomAttackStrategyGoal")
public abstract class PhantomAttackStaggerMixin {
    @Shadow @Final private Phantom this$0;

    @ModifyExpressionValue(method = "tick", at = @At(value = "FIELD", target =
        "Lnet/minecraft/world/entity/monster/Phantom$PhantomAttackStrategyGoal;nextSweepTick:I",
        opcode = Opcodes.GETFIELD, ordinal = 0))
    private int aetherial$holdNextSwoop(int ordinary) {
        int interval = ((net.minecraft.world.entity.ai.goal.Goal)(Object)this).requiresUpdateEveryTick() ? 1 : 2;
        return AeStagger.holdAttackTick(this.this$0, interval) ? ordinary + 1 : ordinary;
    }
}
