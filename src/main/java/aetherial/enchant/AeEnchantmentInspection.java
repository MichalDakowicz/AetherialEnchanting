package aetherial.enchant;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import aetherial.rune.AeRunes;

/**
 * Read-only inputs for an enchantment lookup, available to both client surfaces and headless tests.
 *
 * <p>Preview odds run through the actual roll's display path on a private component copy. Reimplementing
 * its two eligibility gates here would eventually warn about an enchantment that the game refuses to roll.
 * The copy contains only the chosen enchantment and Grounding, so the answer belongs to this enchantment,
 * not its neighbours. Books and runes supply levels for inspection but never supply active modifiers.
 */
public final class AeEnchantmentInspection {
    private AeEnchantmentInspection() {}

    public static List<Holder<Enchantment>> entries(RegistryAccess access, ItemStack hovered, boolean itemOnly) {
        if (itemOnly) {
            return List.copyOf(EnchantmentHelper.getEnchantmentsForCrafting(hovered).keySet());
        }
        return access.lookupOrThrow(Registries.ENCHANTMENT).listElements()
            .map(holder -> (Holder<Enchantment>) holder).toList();
    }

    public static double chance(RegistryAccess access, Holder<Enchantment> enchantment, int level, ItemStack context) {
        boolean applied = !context.isEmpty() && !context.has(DataComponents.STORED_ENCHANTMENTS)
            && !AeRunes.isRune(context);
        ItemStack preview = applied ? context.copy() : new ItemStack(net.minecraft.world.item.Items.BOOK);
        ItemEnchantments active = applied
            ? context.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY) : ItemEnchantments.EMPTY;
        ItemEnchantments.Mutable chosen = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (Holder<Enchantment> candidate : active.keySet()) {
            if (candidate.is(AeEnchantments.GROUNDING)) {
                chosen.set(candidate, active.getLevel(candidate));
            }
        }
        chosen.set(enchantment, level);
        preview.set(DataComponents.ENCHANTMENTS, chosen.toImmutable());
        // Every applicable action uses the same per-enchantment curve. max avoids counting one enchantment
        // several times merely because Unbreaking has several possible triggers.
        double chance = 0;
        for (BacklashAction action : BacklashAction.values()) {
            chance = Math.max(chance, AeBacklashRoll.chanceFor(access, preview, action));
        }
        return chance;
    }
}
