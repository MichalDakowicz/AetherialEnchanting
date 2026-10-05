package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import aetherial.enchant.AeCurator;
import aetherial.enchant.CuratorRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@Mixin(BrushItem.class)
public class BrushItemCuratorMixin {
    @ModifyConstant(method = "onUseTick", constant = @Constant(intValue = 10))
    private int aetherial$curatorStrokeInterval(int original, Level world, LivingEntity user,
                                                 ItemStack brush, int ticksRemaining) {
        return CuratorRules.strokeInterval(AeCurator.level(world, brush));
    }

    @ModifyConstant(method = "onUseTick", constant = @Constant(intValue = 5))
    private int aetherial$curatorStrokeOffset(int original, Level world, LivingEntity user,
                                               ItemStack brush, int ticksRemaining) {
        return CuratorRules.strokeOffset(AeCurator.level(world, brush));
    }
}
