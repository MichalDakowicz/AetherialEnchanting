package aetherial.rune;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import aetherial.enchant.AeCeilings;
import aetherial.enchant.AeCoexistence;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.enchant.AeWidenings;
import aetherial.enchant.InscriptionCost;
import aetherial.extract.Purse;
import aetherial.integrity.AeIntegrityGrant;
import aetherial.registry.AeDataComponents;

/** A prepared physical rune moves once, at its own workstation, with the existing transfer currency price. */
public final class AeRuneApplication {
    public enum Verdict { ALLOWED, NEEDS_ITEM, NEEDS_RUNE, ONE_ITEM, UNSUPPORTED, INCOMPATIBLE, ALREADY_PRESENT,
        ABOVE_CEILING, NEEDS_CURRENCY }
    public record Result(Verdict verdict, ItemStack output) {
        public boolean succeeded() { return this.verdict == Verdict.ALLOWED; }
    }
    private AeRuneApplication() {}

    public static InscriptionCost.Price price(ItemStack rune) {
        if (!AeRunes.isPrepared(rune)) return InscriptionCost.transfer(1, 1);
        ItemEnchantments carried = AeRunes.enchantments(rune);
        Holder<Enchantment> only = carried.keySet().iterator().next();
        return InscriptionCost.transfer(carried.getLevel(only),
            InscriptionCost.rarity(only.value().getWeight(), only.value().getAnvilCost()));
    }

    public static Verdict check(RegistryAccess access, ItemStack target, ItemStack rune, Purse purse) {
        if (target.isEmpty()) return Verdict.NEEDS_ITEM;
        if (!AeRunes.isPrepared(rune)) return Verdict.NEEDS_RUNE;
        if (target.getCount() != 1) return Verdict.ONE_ITEM;
        if (target.is(Items.BOOK) || target.is(Items.ENCHANTED_BOOK) || AeRunes.isRune(target)) {
            return Verdict.UNSUPPORTED;
        }
        ItemEnchantments carried = AeRunes.enchantments(rune);
        Holder<Enchantment> only = carried.keySet().iterator().next();
        int level = carried.getLevel(only);
        if (level > AeCeilings.ceilingFor(access, only)) return Verdict.ABOVE_CEILING;
        if (!AeWidenings.canPlace(access, only, target)) return Verdict.UNSUPPORTED;
        ItemEnchantments existing = EnchantmentHelper.getEnchantmentsForCrafting(target);
        if (existing.getLevel(only) >= level) return Verdict.ALREADY_PRESENT;
        if (only.is(AeEnchantments.PHANTOM_MANTLE) && target.has(AeDataComponents.PHANTOM_GLIDER_WEAR)) {
            return Verdict.ALREADY_PRESENT;
        }
        // A standalone workstation has no convergence structure. Allowed coexistence pairs remain available;
        // unrelated incompatibilities still refuse before either currency or physical carrier is consumed.
        for (Holder<Enchantment> other : existing.keySet()) {
            if (!other.equals(only) && !Enchantment.areCompatible(other, only)
                    && !AeCoexistence.canCoexist(access, other, only)) return Verdict.INCOMPATIBLE;
        }
        InscriptionCost.Price price = price(rune);
        return purse.essence() >= price.essence() && purse.experiencePoints() >= price.experience()
            ? Verdict.ALLOWED : Verdict.NEEDS_CURRENCY;
    }

    public static Result apply(RegistryAccess access, ItemStack target, ItemStack rune, Purse purse) {
        Verdict verdict = check(access, target, rune, purse);
        if (verdict != Verdict.ALLOWED) return new Result(verdict, ItemStack.EMPTY);
        InscriptionCost.Price price = price(rune);
        if (!purse.take(price.essence(), price.experience())) return new Result(Verdict.NEEDS_CURRENCY, ItemStack.EMPTY);
        ItemStack output = target.copy();
        ItemEnchantments carried = AeRunes.enchantments(rune);
        Holder<Enchantment> only = carried.keySet().iterator().next();
        output.enchant(only, carried.getLevel(only));
        if (only.is(AeEnchantments.PHANTOM_MANTLE)) AePhantomMantle.bind(output, AePhantomMantle.wear(rune));
        AeIntegrityGrant.ensureFor(access, output);
        rune.shrink(1);
        return new Result(Verdict.ALLOWED, output);
    }
}
