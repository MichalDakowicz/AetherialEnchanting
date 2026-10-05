package aetherial.mixin;

import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LightningBolt.class)
public interface LightningBoltCasterFireInvoker {
    @Invoker("spawnFire")
    void aetherial$spawnFire(int additionalSources);
}
