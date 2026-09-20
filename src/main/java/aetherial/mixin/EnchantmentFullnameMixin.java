package aetherial.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;

import aetherial.AetherialEnchanting;
import aetherial.enchant.OverCap;
import aetherial.tooltip.EnchantmentTint;

/**
 * Colours the name and the level numeral of an enchantment line separately.
 *
 * <p><b>Why a Mixin, when this mod avoids them everywhere else.</b>
 * {@code Enchantment.getFullname(Holder, int)} is {@code static} and hardcodes its colour — red for
 * {@code EnchantmentTags.CURSE}, gray for everything else — and {@code ItemEnchantments.addToTooltip} calls it
 * directly at both of its call sites with no NeoForge hook in between. §36 of the workspace API notes carries
 * the proof. The alternative, rewriting the finished component from a tooltip event, means locating the level
 * numeral inside an already-translated string, which breaks in every locale that does not format it the way
 * {@code en_us} does. There is no third option.
 *
 * <p><b>Why it is a common mixin and not a client one.</b> A tooltip is a client thing, but this method is not:
 * {@code EnchantCommand} calls it server-side to report what it granted. Registering this under {@code client}
 * would make a command's output disagree with the tooltip describing the same item on a dedicated server.
 * Nothing it touches is client-only — the colours are plain ints in {@code AeColours}, which is why that class
 * sits outside {@code client/}.
 *
 * <p><b>Why it injects at HEAD and usually does nothing.</b> Every enchantment line in the game passes through
 * this one method, including other mods'. {@link EnchantmentTint#tints} is checked first and the injection
 * returns without cancelling whenever this mod has nothing to say, so vanilla's own implementation — and any
 * other mod's mixin on it — runs untouched for every ordinary line. Rebuilding the component unconditionally
 * would have been simpler and would have made this mod the sole author of a string it has no business owning.
 */
@Mixin(Enchantment.class)
public class EnchantmentFullnameMixin {
    @Inject(method = "getFullname", at = @At("HEAD"), cancellable = true)
    private static void aetherial$tintNameAndNumeral(Holder<Enchantment> enchantment, int level,
                                                     CallbackInfoReturnable<Component> cir) {
        // A curse keeps vanilla's red, always, even one of ours and even over cap. The red is a warning that
        // the player cannot get rid of this, which is a different and more urgent thing than the warning our
        // ramp carries; overwriting it would hide the worse news behind the better-looking one.
        if (enchantment.is(EnchantmentTags.CURSE)) {
            return;
        }

        int depthPastCap = OverCap.depthPastCap(level, enchantment.value().getMaxLevel());
        boolean ours = enchantment.unwrapKey()
                .map(key -> AetherialEnchanting.MOD_ID.equals(key.identifier().getNamespace()))
                .orElse(false);
        if (!EnchantmentTint.tints(depthPastCap, ours)) {
            return;
        }

        // Rebuilt in vanilla's own order, because the order is load-bearing rather than stylistic:
        // mergeStyles sets the style of the root component only, so the numeral has to be appended *after* it
        // to escape the name's colour. Appending first and merging afterwards would paint both the same and
        // silently undo the entire point of this class.
        MutableComponent line = enchantment.value().description().copy();
        line = ComponentUtils.mergeStyles(line,
                Style.EMPTY.withColor(EnchantmentTint.nameColour(ours)));

        // Vanilla's own condition for showing a numeral at all: a lone level on a single-level enchantment is
        // noise. Kept exactly, so a line this mod declines to renumber still reads identically to vanilla's.
        if (level != 1 || enchantment.value().getMaxLevel() != 1) {
            line.append(CommonComponents.SPACE).append(
                    Component.translatable("enchantment.level." + level)
                            .withColor(EnchantmentTint.numeralColour(depthPastCap)));
        }

        cir.setReturnValue(line);
    }
}
