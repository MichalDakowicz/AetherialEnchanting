package aetherial.mixin;

import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

@Mixin(ItemStack.class)
public interface ItemStackDuskDamageInvoker {
    @Invoker("applyDamage")
    void aetherial$applyDuskWear(int newDamage, LivingEntity owner, Consumer<Item> onBreak);
}
