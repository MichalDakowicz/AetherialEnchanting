package aetherial.mixin;

import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeVolatility;

@Mixin(ItemStack.class)
public abstract class ItemStackVolatilityMixin {
    @Redirect(method = "applyDamage(ILnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void aetherial$explodeBrokenItem(ItemStack stack, int count, int damage, LivingEntity owner,
                                             Consumer<Item> onBreak) {
        boolean volatileItem = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY)
            .entrySet().stream().anyMatch(entry -> entry.getIntValue() > 0 && entry.getKey().is(AeEnchantments.VOLATILITY));
        // Shrink first. Exploding while broken armor is still equipped can damage that same piece again,
        // recursively causing explosions before the original break ever consumes it.
        stack.shrink(count);
        if (volatileItem) AeVolatility.broken(owner);
    }
}
