package aetherial.mixin;

import aetherial.enchant.AeLightningStrike;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityLightningStrikeMixin {
    @Inject(method = "thunderHit", at = @At("HEAD"), cancellable = true)
    private void aetherial$protectCaster(ServerLevel level, LightningBolt bolt, CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        if (AeLightningStrike.isCaster(bolt, entity)) {
            entity.hurt(entity.damageSources().lightningBolt(), bolt.getDamage() * 0.25F);
            ci.cancel();
        }
    }
}
