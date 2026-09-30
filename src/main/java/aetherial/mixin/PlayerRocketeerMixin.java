package aetherial.mixin;

import aetherial.enchant.AeRocketeer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerRocketeerMixin {
    @Inject(method = "travel(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"))
    private void aetherial$finishTakeoff(Vec3 input, CallbackInfo callback) {
        AeRocketeer.beforeTravel((Player) (Object) this);
    }
}
