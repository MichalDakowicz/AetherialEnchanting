package aetherial.mixin;

import aetherial.client.PhantomMantleIcon;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
public abstract class ItemModelResolverMantleMixin {
    @Inject(method = "updateForTopItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/item/ItemModelResolver;appendItemLayers("
            + "Lnet/minecraft/client/renderer/item/ItemStackRenderState;"
            + "Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/world/item/ItemDisplayContext;"
            + "Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/entity/ItemOwner;I)V"))
    private void aetherial$appendMantleWings(ItemStackRenderState output, ItemStack item,
                                             ItemDisplayContext context, @Nullable Level level,
                                             @Nullable ItemOwner owner, int seed, CallbackInfo ci) {
        PhantomMantleIcon.appendUnderlay((ItemModelResolver) (Object) this, output, item, context, level, owner, seed);
    }
}
