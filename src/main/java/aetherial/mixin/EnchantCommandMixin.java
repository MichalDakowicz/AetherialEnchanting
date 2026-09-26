package aetherial.mixin;

import java.util.Collection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.server.commands.EnchantCommand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.Enchantment;

import aetherial.enchant.AeCeilings;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.registry.AeDataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Lets {@code /enchant} reach this mod's declared ceilings instead of stopping at vanilla's {@code max_level}.
 *
 * <p><b>Why a mixin.</b> {@code EnchantCommand.enchant} refuses a level above {@code max_level} itself, before
 * anything the mod could hook:
 *
 * <pre>{@code
 * if (level > enchantment.getMaxLevel()) {
 *     throw ERROR_LEVEL_TOO_HIGH.create(level, enchantment.getMaxLevel());
 * }
 * }</pre>
 *
 * <p>There is no event in front of it and no way to replace one node of a registered Brigadier tree, so the
 * only way in is the comparison itself. That is a narrow thing to change: one method, one call, and every
 * enchantment nobody has filed a ceiling for behaves exactly as it did before.
 *
 * <p><b>It respects the declared ceiling rather than removing the limit.</b> Each enchantment declaring its own
 * ceiling is the mod's rule, not a gate it works around — see §7 — and the altar is held to it, so a command
 * that handed out Sharpness 50 would be testing something no player can reach. §37's census is the other half
 * of the reason: several vanilla enchantments flatline well before any number a curious operator would type,
 * and an arbitrarily high level would mostly produce a tooltip and no effect. The route with no limit at all
 * already exists and is documented — {@code /give @s diamond_sword[enchantments={"minecraft:sharpness":50}]}
 * writes the component directly, because §36 is that nothing clamps it.
 *
 * <p><b>It cannot make the command stricter</b>, which is what makes this safe to apply to every enchantment
 * in the game rather than only to ours. {@code AeCeilings.ceilingFor} falls back to the vanilla maximum when
 * no datapack declares a ceiling, and {@code OverCap.clampCeiling} clamps a declared ceiling <em>up</em> to
 * that maximum — so the redirect's answer is never smaller than the value it replaced.
 *
 * <p><b>Redirected twice on purpose.</b> Vanilla calls {@code getMaxLevel} once for the comparison and once for
 * the error message's second argument, and both should be the ceiling: an operator who types
 * {@code /enchant @s sharpness 12} is told the limit is 7, which is how they find out the ceiling exists at
 * all. {@code require = 2} states that rather than leaving it to a default — if a future version calls it once,
 * this fails at class load instead of silently reporting vanilla's number in the error.
 *
 * <p><b>The holder is what the ceiling is looked up by, not the {@link Enchantment}.</b> The redirect receiver
 * is the value, and a value has no registry id — {@code AeCeilings} keys on the holder's key, exactly as
 * {@code AeBacklash} and {@code AeCoexistence} do. So the holder is taken from the target method's own
 * parameters, which Mixin appends to the handler.
 *
 * <p><b>Common, not client.</b> Commands run on the server, including the integrated one, and
 * {@code CommandSourceStack} is where the {@code RegistryAccess} the datapack registry needs comes from.
 *
 * <p><b>What this does not change.</b> {@code /enchant} still enforces {@code supported_items} and
 * {@code exclusive_set} — the other two generation gates §39 and §40 describe — so it will not put Protection
 * on an elytra or Infinity beside Mending even though the altar may. Those are {@code AeWidenings} and
 * {@code AeCoexistence}, they are still unreached, and widening them here was not asked for.
 */
@Mixin(EnchantCommand.class)
public class EnchantCommandMixin {
    /**
     * Answers with the ceiling this mod declares for the enchantment being applied.
     *
     * @param enchantment the redirect's receiver, unused — see the class javadoc on why the holder is used.
     */
    @Redirect(
        method = "enchant(Lnet/minecraft/commands/CommandSourceStack;Ljava/util/Collection;"
            + "Lnet/minecraft/core/Holder;I)I",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"),
        require = 2)
    private static int aetherial$declaredCeiling(Enchantment enchantment, CommandSourceStack source,
                                                 Collection<? extends Entity> targets,
                                                 Holder<Enchantment> holder, int level) {
        return AeCeilings.ceilingFor(source.registryAccess(), holder);
    }

    @Inject(method = "enchant(Lnet/minecraft/commands/CommandSourceStack;Ljava/util/Collection;"
        + "Lnet/minecraft/core/Holder;I)I", at = @At("RETURN"))
    private static void aetherial$completeAdminMantle(CommandSourceStack source,
                                                        Collection<? extends Entity> targets,
                                                        Holder<Enchantment> holder, int level,
                                                        CallbackInfoReturnable<Integer> result) {
        if (!holder.is(AeEnchantments.PHANTOM_MANTLE)) return;
        // /enchant is an operator route with no physical offering. Giving the resulting enchantment a full
        // glider pool keeps it functional and recoverable through altar extraction rather than minting a glyph
        // whose hidden elytra state is missing.
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                ItemStack item = living.getMainHandItem();
                if (!item.has(AeDataComponents.PHANTOM_GLIDER_WEAR)
                        && EnchantmentHelper.getEnchantmentsForCrafting(item).getLevel(holder) > 0) {
                    AePhantomMantle.bind(item, 0);
                }
            }
        }
    }
}
