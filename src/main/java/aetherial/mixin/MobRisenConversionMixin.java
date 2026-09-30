package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import aetherial.registry.AeAttachments;

@Mixin(Mob.class)
public abstract class MobRisenConversionMixin {
    @Inject(method = "convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)Lnet/minecraft/world/entity/Mob;",
        at = @At("RETURN"))
    private void aetherial$preserveReturnLimit(EntityType<?> type, ConversionParams params, EntitySpawnReason reason,
                                               ConversionParams.AfterConversion<?> after,
                                               CallbackInfoReturnable<Mob> result) {
        // Drowning or curing must not erase the once-per-mob limit merely by changing the entity's type.
        Mob converted = result.getReturnValue();
        if (converted != null && ((Mob) (Object) this).getData(AeAttachments.RISEN_RETURNED)) {
            converted.setData(AeAttachments.RISEN_RETURNED, true);
        }
    }
}
