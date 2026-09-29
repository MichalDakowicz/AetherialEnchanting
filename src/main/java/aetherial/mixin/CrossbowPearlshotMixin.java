package aetherial.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

import aetherial.enchant.AePearlshot;

@Mixin(CrossbowItem.class)
public class CrossbowPearlshotMixin {
    @WrapOperation(method = "performShooting", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/item/CrossbowItem;shoot(Lnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;"
            + "Lnet/minecraft/world/item/ItemStack;Ljava/util/List;FFZ"
            + "Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void aetherial$addPearl(CrossbowItem crossbow, ServerLevel level, LivingEntity shooter,
                                    InteractionHand hand, ItemStack weapon, List<ItemStack> projectiles,
                                    float power, float uncertainty, boolean critical, LivingEntity target,
                                    Operation<Void> original) {
        original.call(crossbow, level, shooter, hand, weapon, projectiles,
            power, uncertainty, critical, target);
        if (shooter instanceof Player player && projectiles.stream().anyMatch(stack -> stack.is(ItemTags.ARROWS))) {
            AePearlshot.shootCrossbow(level, player, weapon, power, uncertainty);
        }
    }
}
