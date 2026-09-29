package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.ClimberSpeed;

@Mixin(LivingEntity.class)
public abstract class LivingEntityClimberMixin {
    // The vanilla ladder clamp and sneak-to-hold behavior run before this move. Scaling the actual vertical
    // displacement here keeps both intact; scaling input or stored velocity would change the next tick's
    // control response, and changing the generic move path would speed falls away from a climbable block.
    @ModifyArg(method = "handleRelativeFrictionAndCalculateMovement", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/LivingEntity;move(Lnet/minecraft/world/entity/MoverType;"
            + "Lnet/minecraft/world/phys/Vec3;)V"), index = 1)
    private Vec3 aetherial$climberVerticalMove(Vec3 movement) {
        LivingEntity living = (LivingEntity) (Object) this;
        if (!(living instanceof Player player) || movement.y == 0.0 || !player.onClimbable()) {
            return movement;
        }

        BlockState state = player.getInBlockState();
        if (!state.is(Blocks.LADDER) && !state.is(Blocks.SCAFFOLDING)
            && !state.is(Blocks.VINE) && !state.is(BlockTags.CAVE_VINES)
            && !state.is(Blocks.WEEPING_VINES) && !state.is(Blocks.WEEPING_VINES_PLANT)
            && !state.is(Blocks.TWISTING_VINES) && !state.is(Blocks.TWISTING_VINES_PLANT)) {
            return movement;
        }

        int level = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.CLIMBER)
            .map(player.getItemBySlot(EquipmentSlot.CHEST).getEnchantments()::getLevel).orElse(0);
        double multiplier = ClimberSpeed.multiplier(level);
        return multiplier == 1.0 ? movement : new Vec3(movement.x, movement.y * multiplier, movement.z);
    }
}
