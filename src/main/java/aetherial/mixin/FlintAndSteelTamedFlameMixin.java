package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import aetherial.enchant.AeEnchantments;
import aetherial.registry.AeBlocks;

@Mixin(FlintAndSteelItem.class)
public class FlintAndSteelTamedFlameMixin {
    @Redirect(method = "useOn", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/block/BaseFireBlock;getState(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState aetherial$chooseTamedFire(BlockGetter level, BlockPos pos, UseOnContext context) {
        BlockState vanilla = BaseFireBlock.getState(level, pos);
        var enchantment = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.TAMED_FLAME);
        // Soul fire already cannot spread; candles, campfires and TNT use other vanilla branches entirely.
        return vanilla.is(Blocks.FIRE) && EnchantmentHelper.getItemEnchantmentLevel(enchantment, context.getItemInHand()) > 0
            ? AeBlocks.TAMED_FIRE.get().withPropertiesOf(vanilla) : vanilla;
    }
}
