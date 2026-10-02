package aetherial.mixin;

import aetherial.enchant.RocketeerJumpInput;
import aetherial.enchant.AeRocketeer;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerRocketeerMixin implements RocketeerJumpInput {
    @Shadow public ClientInput input;
    @Unique private boolean aetherial$previousJump;
    @Unique private boolean aetherial$freshJump;
    @Unique private boolean aetherial$doublePress;

    // Read after NeoForge's input event so remapping and other mods' input edits stay in control. Reading
    // at aiStep's head would see last tick's input and miss the jump being simulated this tick.
    @Inject(method = "aiStep", at = @At(value = "INVOKE", target =
        "Lnet/neoforged/neoforge/client/ClientHooks;onMovementInputUpdate"
            + "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/client/player/ClientInput;)V",
        shift = At.Shift.AFTER))
    private void aetherial$captureJump(CallbackInfo callback) {
        boolean jumping = this.input.keyPresses.jump();
        this.aetherial$freshJump = jumping && !this.aetherial$previousJump;
        this.aetherial$doublePress = AeRocketeer.predictPress((LocalPlayer) (Object) this,
            this.aetherial$previousJump, jumping);
        this.aetherial$previousJump = jumping;
    }

    @Override
    public boolean aetherial$freshRocketeerJump() {
        return this.aetherial$freshJump;
    }

    @Override
    public boolean aetherial$doubleRocketeerPress() {
        return this.aetherial$doublePress;
    }
}
