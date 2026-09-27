package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.jspecify.annotations.Nullable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;

import aetherial.enchant.AeDoubleHook;
import aetherial.registry.AeAttachments;

@Mixin(FishingHook.class)
public class FishingHookDoubleHookMixin implements AeDoubleHook {
    @Shadow
    private int nibble;

    @Unique
    private @Nullable FishingHook aetherial$companion;

    @Override
    public void aetherial$setCompanion(@Nullable FishingHook companion) {
        this.aetherial$companion = companion;
    }

    @Override
    public @Nullable FishingHook aetherial$getCompanion() {
        return this.aetherial$companion;
    }

    @Override
    public boolean aetherial$hasBite() {
        return this.nibble > 0;
    }

    // Vanilla clears player.fishing whenever any hook disappears. A companion can expire first, so only the
    // hook currently held by that field may clear it; otherwise the primary cast becomes impossible to reel.
    @Inject(method = "updateOwnerInfo", at = @At("HEAD"), cancellable = true)
    private void aetherial$keepPrimaryHook(@Nullable FishingHook replacement, CallbackInfo callback) {
        if (replacement != null) {
            return;
        }
        FishingHook hook = (FishingHook) (Object) this;
        Player owner = hook.getPlayerOwner();
        if (owner != null && owner.fishing != hook) {
            callback.cancel();
        }
    }

    // A primary hook can vanish without a rod click (distance, rod swap, death). Remove its companion too.
    @Inject(method = "remove", at = @At("HEAD"))
    private void aetherial$removeCompanion(Entity.RemovalReason reason, CallbackInfo callback) {
        if (this.aetherial$companion != null && !this.aetherial$companion.isRemoved()) {
            this.aetherial$companion.discard();
        }
    }

    // The server can transfer player.fishing after reeling the primary. Clients do not receive that field,
    // so the primary's removal must select its already spawned companion to let the next rod click reel it.
    @Inject(method = "onClientRemoval", at = @At("TAIL"))
    private void aetherial$transferClientPointer(CallbackInfo callback) {
        FishingHook hook = (FishingHook) (Object) this;
        Player owner = hook.getPlayerOwner();
        if (owner == null || owner.fishing != null
            || hook.getData(AeAttachments.DOUBLE_HOOK_SECONDARY.get())) {
            return;
        }
        var others = hook.level().getEntitiesOfClass(FishingHook.class,
            owner.getBoundingBox().inflate(33.0), candidate -> candidate != hook
                && candidate.getPlayerOwner() == owner
                && candidate.getData(AeAttachments.DOUBLE_HOOK_SECONDARY.get()));
        if (!others.isEmpty()) {
            owner.fishing = others.getFirst();
        }
    }
}
