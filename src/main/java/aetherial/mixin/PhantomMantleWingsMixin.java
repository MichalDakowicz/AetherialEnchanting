package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import aetherial.registry.AeDataComponents;

@Mixin(WingsLayer.class)
public abstract class PhantomMantleWingsMixin {
    @Redirect(method = "submit", at = @At(value = "FIELD",
        target = "Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;chestEquipment"
            + ":Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack aetherial$visibleWings(HumanoidRenderState state) {
        ItemStack chest = state.chestEquipment;
        // WingsLayer asks the chest equipment asset for its WINGS layer. Armour assets lack one, while the
        // normal elytra asset already follows player skins and capes. Substitute only for this layer's read.
        return chest.has(AeDataComponents.PHANTOM_GLIDER_WEAR) ? new ItemStack(Items.ELYTRA) : chest;
    }
}
