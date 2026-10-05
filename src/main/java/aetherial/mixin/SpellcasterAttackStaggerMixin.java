package aetherial.mixin;

import aetherial.enchant.AeStagger;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Evoker and Illusioner spells use a warmup counter rather than a ranged goal. */
@Mixin(targets = "net.minecraft.world.entity.monster.illager.SpellcasterIllager$SpellcasterUseSpellGoal")
public abstract class SpellcasterAttackStaggerMixin {
    @Shadow @Final private SpellcasterIllager this$0;
    @Shadow protected int attackWarmupDelay;

    @Inject(method = "tick", at = @At("HEAD"))
    private void aetherial$staggerSpellWarmup(CallbackInfo callback) {
        int interval = ((net.minecraft.world.entity.ai.goal.Goal)(Object)this).requiresUpdateEveryTick() ? 1 : 2;
        if (this.attackWarmupDelay > 0 && AeStagger.holdAttackTick(this.this$0, interval)) {
            this.attackWarmupDelay++;
        }
    }
}
