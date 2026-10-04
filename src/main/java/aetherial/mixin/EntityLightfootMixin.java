package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import aetherial.enchant.AeLightfoot;
import net.minecraft.world.entity.Entity;

@Mixin(Entity.class)
public class EntityLightfootMixin {
    @Inject(method = "isIgnoringBlockTriggers", at = @At("HEAD"), cancellable = true)
    private void aetherial$ignoreTriggersWithLightfoot(CallbackInfoReturnable<Boolean> cir) {
        // Vanilla's one flag is consulted by both pressure plate variants and tripwire. Altering only this
        // flag preserves each block's entity query and lets another nearby entity still activate it.
        if (AeLightfoot.isWearing((Entity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
