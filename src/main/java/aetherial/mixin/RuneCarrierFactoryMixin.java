package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.rune.AeRunes;

/**
 * Vanilla's creative parent/search catalogues call this factory for every registered enchantment without
 * checking acquisition tags. Filtering only our own tab left Rune books in vanilla and JEI catalogues.
 * Replacing the five Rune results here also keeps other callers of the shared factory on physical runes.
 */
@Mixin(EnchantmentHelper.class)
public final class RuneCarrierFactoryMixin {
    @Inject(method = "createBook", at = @At("HEAD"), cancellable = true)
    private static void aetherial$runeCarrier(EnchantmentInstance enchantment,
                                              CallbackInfoReturnable<ItemStack> result) {
        if (!AeEnchantmentProfile.isRune(enchantment.enchantment())) return;
        ItemStack rune = AeRunes.create(enchantment.enchantment(), enchantment.level());
        // This factory supplies creative/admin carriers, like /enchant's completed wing bond. Survival
        // preparation still goes through the altar and pays its physical elytra and artifact requirements.
        if (enchantment.enchantment().is(AeEnchantments.PHANTOM_MANTLE)) AePhantomMantle.bind(rune, 0);
        result.setReturnValue(rune);
    }
}
