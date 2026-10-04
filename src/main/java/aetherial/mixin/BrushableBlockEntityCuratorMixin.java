package aetherial.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import aetherial.enchant.AeCurator;
import aetherial.enchant.CuratorRules;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;

@Mixin(BrushableBlockEntity.class)
public class BrushableBlockEntityCuratorMixin {
    @ModifyConstant(method = "brush", constant = @Constant(longValue = 10L))
    private long aetherial$curatorBrushCooldown(long original, long gameTime, ServerLevel world,
                                                 LivingEntity user, Direction direction, ItemStack brush) {
        // The block has its own cooldown apart from BrushItem's animation timer. Both must move together
        // or faster strokes animate but fail to advance the dusting state.
        return CuratorRules.strokeInterval(AeCurator.level(world, brush));
    }

    @WrapOperation(method = "unpackLootTable", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems("
            + "Lnet/minecraft/world/level/storage/loot/LootParams;J)"
            + "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> aetherial$curatorRareReroll(LootTable table, LootParams params, long seed,
        Operation<ObjectArrayList<ItemStack>> original, @Local(argsOnly = true) ServerLevel world,
        @Local(argsOnly = true) ItemInstance brush) {
        return AeCurator.loot(world, table, params, seed, brush, () -> original.call(table, params, seed));
    }
}
