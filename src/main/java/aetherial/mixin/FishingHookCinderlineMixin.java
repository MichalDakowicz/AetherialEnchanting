package aetherial.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootTable;

import aetherial.AetherialEnchanting;
import aetherial.enchant.AeFishingHook;
import aetherial.registry.AeAttachments;

@Mixin(FishingHook.class)
public abstract class FishingHookCinderlineMixin implements AeFishingHook {
    private static final ResourceKey<LootTable> AETHERIAL_LAVA_FISHING =
        ResourceKey.create(Registries.LOOT_TABLE, AetherialEnchanting.id("gameplay/lava_fishing"));

    @Override
    public void aetherial$setCinderline(boolean enabled) {
        ((FishingHook) (Object) this).setData(AeAttachments.CINDERLINE_HOOK.get(), enabled);
    }

    @Override
    public boolean aetherial$hasCinderline() {
        return ((FishingHook) (Object) this).getData(AeAttachments.CINDERLINE_HOOK.get());
    }

    // Vanilla only recognizes water when it enters BOBBING and on each later tick. Extend both checks so lava
    // uses the existing bite timer and retrieve path; replacing the whole tick would strand other fishing mods.
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean aetherial$bobInLava(FluidState state, TagKey<Fluid> tag, Operation<Boolean> original) {
        return original.call(state, tag) || tag == FluidTags.WATER && this.aetherial$hasCinderline()
            && state.is(FluidTags.LAVA);
    }

    // Cinderline marks only its own bobber. Other fishing hooks keep vanilla lava destruction.
    public boolean fireImmune() {
        return this.aetherial$hasCinderline() || ((FishingHook) (Object) this).getType().fireImmune();
    }

    @ModifyExpressionValue(method = "retrieve", at = @At(value = "FIELD", target =
        "Lnet/minecraft/world/level/storage/loot/BuiltInLootTables;FISHING:Lnet/minecraft/resources/ResourceKey;"))
    private ResourceKey<LootTable> aetherial$lavaLoot(ResourceKey<LootTable> original) {
        FishingHook hook = (FishingHook) (Object) this;
        return this.aetherial$hasCinderline()
            && hook.level().getFluidState(hook.blockPosition()).is(FluidTags.LAVA)
                ? AETHERIAL_LAVA_FISHING : original;
    }
}
