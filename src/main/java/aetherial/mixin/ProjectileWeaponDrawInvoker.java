package aetherial.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;

/** Reuse vanilla ammo consumption and Multishot handling without widening its protected draw method. */
@Mixin(ProjectileWeaponItem.class)
public interface ProjectileWeaponDrawInvoker {
    @Invoker("draw")
    static List<ItemStack> aetherial$draw(ItemStack weapon, ItemStack ammo, LivingEntity shooter) {
        throw new AssertionError("mixin invoker unavailable");
    }
}
