package aetherial.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;

import aetherial.enchant.DoubleHookChance;
import aetherial.registry.AeAttachments;

@Mixin(FishingHook.class)
public class FishingHookDoubleHookMixin {
    // Wrap the loot roll before ItemFishedEvent rather than spawning a bonus item afterward. This lets the
    // ordinary event, advancement, XP, stats, and other mods see both catches, including Cinderline's lava table.
    @WrapOperation(method = "retrieve", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems("
            + "Lnet/minecraft/world/level/storage/loot/LootParams;)"
            + "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> aetherial$secondCatch(LootTable table, LootParams params,
                                                               Operation<ObjectArrayList<ItemStack>> original) {
        ObjectArrayList<ItemStack> items = original.call(table, params);
        FishingHook hook = (FishingHook) (Object) this;
        int level = hook.getData(AeAttachments.DOUBLE_HOOK_LEVEL.get());
        if (!items.isEmpty() && level > 0 && hook.getRandom().nextFloat() < DoubleHookChance.chance(level)) {
            items.addAll(original.call(table, params));
        }
        return items;
    }
}
