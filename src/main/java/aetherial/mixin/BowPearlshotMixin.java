package aetherial.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import aetherial.enchant.AePearlshot;

@Mixin(BowItem.class)
public class BowPearlshotMixin {
    /**
     * An armed Pearlshot bow with no arrow answers the click with {@code CONSUME}: a success that starts no draw,
     * swings nothing ({@code SwingSource.NONE}, on the client and in {@code handleUseItem} alike) and touches no
     * stack.
     *
     * <p>It used to answer {@code FAIL}, which is what vanilla's own bow says with no arrow, and that was the bug.
     * {@code Minecraft.startUseItem} tries the main hand and then the offhand and stops only on a
     * {@code Success}; a {@code FAIL} from the useItem call hands the same click to the other hand. Pearlshot is
     * armed only with an ender pearl in that other hand, so every refused draw threw the pearl by hand — the
     * user's report, "shifting with pearl in offhand will just throw it instead of loading the bow". Vanilla gets
     * away with {@code FAIL} because nothing asks a bow to hold a pearl ready in the offhand; this enchantment does,
     * so the refusal has to keep the click. Doing nothing is the rule's answer: no arrow, no shot, and the pearl
     * stays where it was put.
     *
     * <p>The cost, read from the sources and not seen in a client: {@code startUseItem} calls
     * {@code itemInHandRenderer.itemUsed} on every success, so the bow dips as if re-equipped, and again every
     * four ticks while the key is held. No return value avoids it — every success does that — and a pearl
     * thrown away is worse than a bob.
     */
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void aetherial$keepPearlWithoutArrow(Level level, Player player, InteractionHand hand,
                                                  CallbackInfoReturnable<InteractionResult> callback) {
        if (AePearlshot.active(player, player.getItemInHand(hand)) && !AePearlshot.hasArrow(player)) {
            callback.setReturnValue(InteractionResult.CONSUME);
        }
    }

    /**
     * The release asks the same question as the click, through the same helper, so a draw can never end in a shot
     * the click would have refused. With creative now counted, vanilla's own empty-{@code getProjectile} check
     * already stops a survival release with no arrow; this still matters when another mod's
     * {@code LivingGetProjectileEvent} supplies ammo the inventory does not hold, which {@code hasArrow} does not
     * count.
     */
    @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
    private void aetherial$requireArrowOnRelease(ItemStack bow, Level level, LivingEntity shooter,
                                                  int remainingTime, CallbackInfoReturnable<Boolean> callback) {
        if (shooter instanceof Player player && AePearlshot.active(player, bow)
                && !AePearlshot.hasArrow(player)) {
            callback.setReturnValue(false);
        }
    }

    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/item/BowItem;draw(Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/List;"))
    private List<ItemStack> aetherial$keepArrowForPearl(ItemStack weapon, ItemStack ammo,
                                                         LivingEntity shooter, Operation<List<ItemStack>> original) {
        if (shooter instanceof Player player && AePearlshot.active(player, weapon)) {
            return List.of(ammo.copyWithCount(1));
        }
        return original.call(weapon, ammo, shooter);
    }
}
