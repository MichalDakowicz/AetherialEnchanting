package aetherial.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Game tests advance only the verified vanilla item-use method, avoiding unrelated AI ticks. */
@Mixin(LivingEntity.class)
public interface LivingEntityStaggerItemUseInvoker {
    @Invoker("updateUsingItem")
    void aetherial$updateUsingItem(ItemStack item);
}
