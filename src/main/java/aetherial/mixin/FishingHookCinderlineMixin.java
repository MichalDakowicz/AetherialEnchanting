package aetherial.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
        return this.aetherial$isLavaFishing() ? AETHERIAL_LAVA_FISHING : original;
    }

    // Vanilla spawns a catch at the bobber's coordinates. In lava, that leaves the item submerged before
    // its upward reel velocity can move it, so the first entity tick can burn it. Start it above the fluid
    // surface; keep vanilla's velocity, event, XP, and stat path for both ordinary and Double Hook catches.
    @WrapOperation(method = "retrieve", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean aetherial$raiseLavaCatch(Level level, Entity entity, Operation<Boolean> original) {
        if (entity instanceof ItemEntity && this.aetherial$isLavaFishing()) {
            FishingHook hook = (FishingHook) (Object) this;
            BlockPos pos = hook.blockPosition();
            double surface = pos.getY() + level.getFluidState(pos).getHeight(level, pos);
            entity.setPos(entity.getX(), Math.max(entity.getY(), surface + 0.2), entity.getZ());
        }
        return original.call(level, entity);
    }

    // Vanilla only emits approaching-fish cues over water blocks. Let lava reach those same cue sites,
    // then swap their water particles and bite sound below; otherwise lava fishing gives no warning before a bite.
    @WrapOperation(method = "catchingFish", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z"))
    private boolean aetherial$lavaApproach(BlockState state, Object block, Operation<Boolean> original) {
        return original.call(state, block) || block == Blocks.WATER && this.aetherial$isLavaFishing()
            && state.getFluidState().is(FluidTags.LAVA);
    }

    @ModifyExpressionValue(method = "catchingFish", at = @At(value = "FIELD", target =
        "Lnet/minecraft/core/particles/ParticleTypes;BUBBLE:Lnet/minecraft/core/particles/SimpleParticleType;"))
    private SimpleParticleType aetherial$lavaBubble(SimpleParticleType original) {
        return this.aetherial$isLavaFishing() ? ParticleTypes.LAVA : original;
    }

    @ModifyExpressionValue(method = "catchingFish", at = @At(value = "FIELD", target =
        "Lnet/minecraft/core/particles/ParticleTypes;FISHING:Lnet/minecraft/core/particles/SimpleParticleType;"))
    private SimpleParticleType aetherial$lavaTrail(SimpleParticleType original) {
        return this.aetherial$isLavaFishing() ? ParticleTypes.FLAME : original;
    }

    @ModifyExpressionValue(method = "catchingFish", at = @At(value = "FIELD", target =
        "Lnet/minecraft/core/particles/ParticleTypes;SPLASH:Lnet/minecraft/core/particles/SimpleParticleType;"))
    private SimpleParticleType aetherial$lavaSplash(SimpleParticleType original) {
        return this.aetherial$isLavaFishing() ? ParticleTypes.LAVA : original;
    }

    @ModifyExpressionValue(method = "catchingFish", at = @At(value = "FIELD", target =
        "Lnet/minecraft/sounds/SoundEvents;FISHING_BOBBER_SPLASH:Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent aetherial$lavaBiteSound(SoundEvent original) {
        return this.aetherial$isLavaFishing() ? SoundEvents.LAVA_POP : original;
    }

    private boolean aetherial$isLavaFishing() {
        FishingHook hook = (FishingHook) (Object) this;
        return this.aetherial$hasCinderline()
            && hook.level().getFluidState(hook.blockPosition()).is(FluidTags.LAVA);
    }
}
