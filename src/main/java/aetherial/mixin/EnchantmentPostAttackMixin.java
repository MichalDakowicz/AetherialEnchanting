package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentTarget;

import aetherial.enchant.AeThornsSuppression;

/**
 * Stops a worn enchantment firing its {@code post_attack} effect when this mod's backlash already replaced it.
 *
 * <p><b>Why a Mixin.</b> Thorns' retaliation is not code: it is a {@code post_attack} entry in
 * {@code thorns.json}, applied through {@code EnchantmentHelper.doPostAttackEffects} once the attacker's swing
 * has finished damaging the victim. There is no event between the victim's {@code LivingIncomingDamageEvent},
 * where this mod rolls the backlash, and that call — NeoForge publishes nothing in the gap — so a backlash
 * that is supposed to turn the thorns <i>inward</i> can only add the inward half and leave the outward half
 * firing. That is not section 7's row; it is a bonus. Cancelling the effect is the only way to make the row
 * true, and cancelling a data-driven effect means injecting where it is dispatched.
 *
 * <p><b>Why here and not on the helper.</b> {@code EnchantmentHelper.doPostAttackEffectsWithItemSource} is the
 * target an earlier note in {@code docs/API-NOTES-26.2.md} named, and it is the wrong one twice over. It
 * delegates immediately to {@code doPostAttackEffectsWithItemSourceOnBreak}, which is what actually iterates
 * the victim's equipment — and nineteen classes reach these effects by their own route, so a mixin on one
 * entry point suppresses the thorns of a sword and not those of an arrow. {@code Enchantment.doPostAttack} is
 * beneath all of them, and it is also the narrowest thing that can be cancelled: one enchantment, on one item,
 * for one hit. The alternatives — cancelling the whole dispatch, or the whole victim-side loop — would take
 * every other enchantment on every other piece down with the one that backlashed.
 *
 * <p><b>Why {@code VICTIM} is checked first.</b> The same method dispatches the attacker's own effects a few
 * lines later, and an attacker whose sword happens to be the suppressed stack is a different question this
 * mod has no opinion on. Everything else — every enchantment on every hit in the game, this mod's and other
 * mods' alike — falls through the two guards and runs vanilla's own body untouched.
 *
 * <p><b>Common, not client.</b> Damage resolution is server-side only; {@code ServerLevel} in the signature
 * says so.
 */
@Mixin(Enchantment.class)
public class EnchantmentPostAttackMixin {
    // Matched by full descriptor rather than by name: Enchantment carries two methods called doPostAttack --
    // this one and a static overload taking a TargetedConditionalEffect -- and a bare name matches both,
    // which is a refusal to apply rather than a choice. Unlike the tooltip mixin's compatibilityLevel trap,
    // getting this wrong is loud: aetherial.mixins.json sets defaultRequire 1, so a descriptor that matches
    // nothing is a FATAL InvalidInjectionException the moment Enchantment loads. Verified by breaking it.
    @Inject(
        method = "doPostAttack(Lnet/minecraft/server/level/ServerLevel;ILnet/minecraft/world/item/enchantment/"
            + "EnchantedItemInUse;Lnet/minecraft/world/item/enchantment/EnchantmentTarget;"
            + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V",
        at = @At("HEAD"),
        cancellable = true)
    private void aetherial$suppressBacklashedEffect(ServerLevel serverLevel, int enchantmentLevel,
                                                    EnchantedItemInUse item, EnchantmentTarget forTarget,
                                                    Entity victim, DamageSource damageSource, CallbackInfo ci) {
        if (forTarget != EnchantmentTarget.VICTIM) {
            return;
        }

        // The tick is the scope of the decision, and it is read from the level the effect is firing in rather
        // than remembered, so a suppression left behind by a hit that never reached this point cannot land on
        // somebody else's.
        if (!AeThornsSuppression.suppresses(victim, serverLevel.getGameTime(), item.itemStack(),
                (Enchantment) (Object) this)) {
            return;
        }

        ci.cancel();
    }
}
