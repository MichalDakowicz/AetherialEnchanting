package aetherial.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import aetherial.artifact.AeArtifactGates;
import aetherial.artifact.AeArtifacts;
import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeCeilings;
import aetherial.enchant.AeEnchantmentInspection;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.BacklashAction;
import aetherial.enchant.BacklashFlavour;
import aetherial.enchant.BacklashTiming;

import static aetherial.client.screen.EnchantmentLookupScreen.tr;

/**
 * Resource-pack text paired with live registry facts, shared independently of the screen's layout.
 * Unknown effects remain unknown: an enchantment definition has a name, not a prose explanation, and
 * guessing from its id would promise effects another mod never implemented.
 */
final class LookupDescription {
    private LookupDescription() {}

    static List<Component> lines(RegistryAccess access, Holder<Enchantment> enchantment, int level, ItemStack item) {
        List<Component> lines = new ArrayList<>();
        String id = EnchantmentLookupScreen.id(enchantment);
        lines.add(Enchantment.getFullname(enchantment, level));
        lines.add(Component.literal(id));
        lines.add(tr("detail_category", tr(AeEnchantmentProfile.isAetherial(enchantment)
            ? "category.aetherial" : "category.standard")));
        lines.add(tr("detail_carrier", tr(AeEnchantmentProfile.isRune(enchantment)
            ? "carrier.rune" : "carrier.book")));
        if (AeEnchantmentProfile.isRune(enchantment)) {
            lines.add(tr("rune_application"));
        }
        lines.add(tr("detail_access", tr(AeEnchantmentProfile.isOrdinaryAccess(enchantment)
            ? "access.ordinary" : "access.altar_only")));
        if (id.startsWith("aetherial:")) {
            String artifact = AeArtifactGates.requirement(id.substring("aetherial:".length()), 0, level);
            if (artifact != null) {
                lines.add(tr("artifact_gate", new ItemStack(AeArtifacts.item(artifact)).getHoverName()));
            }
        }
        String description = "enchantment." + id.replace(':', '.') + ".desc";
        lines.add(Language.getInstance().has(description) ? Component.translatable(description) : tr("unknown"));
        lines.add(tr("limits", enchantment.value().getMaxLevel(), AeCeilings.ceilingFor(access, enchantment)));
        if (enchantment.is(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING)) {
            lines.add(tr("seal", AeCeilings.ceilingFor(access, enchantment)));
        }

        var effect = BacklashFlavour.forEnchantment(id);
        if (effect.isEmpty()) {
            lines.add(tr("no_backlash"));
            return lines;
        }
        lines.add(AeBacklash.timingFor(access, enchantment) == BacklashTiming.BASE
            ? tr("base") : tr("over_cap", enchantment.value().getMaxLevel()));
        boolean dangerous = AeBacklash.canBacklash(access, enchantment, level);
        lines.add(tr(dangerous ? "dangerous" : "safe_level"));
        for (BacklashAction action : BacklashAction.values()) {
            if (effect.get().appliesTo(action)) {
                lines.add(tr("trigger", tr("action." + action.name().toLowerCase(Locale.ROOT))));
            }
        }
        String consequence = effect.get().flavour().name().toLowerCase(Locale.ROOT);
        // Fortune, vein mining and auto-smelt now slip rather than destroy drops; Looting fizzles the swing.
        if (effect.get().appliesTo(BacklashAction.BLOCK_BREAK)
                && (effect.get().flavour() == BacklashFlavour.CONSUME_DROP
                    || effect.get().flavour() == BacklashFlavour.MINING_FATIGUE)) {
            consequence = "mining_slip";
        }
        if (effect.get().flavour() == BacklashFlavour.MINING_FATIGUE) consequence = "efficiency_slip";
        lines.add(tr("consequence." + consequence));
        if (dangerous) {
            boolean itemContext = !item.isEmpty() && !item.has(DataComponents.STORED_ENCHANTMENTS)
                && !aetherial.rune.AeRunes.isRune(item);
            double chance = AeEnchantmentInspection.chance(access, enchantment, level, item);
            lines.add(tr(itemContext ? "chance_item" : "chance_reference", percent(chance)));
            // "This level can turn on you" followed by "0.00%" is a panel arguing with itself, and it became
            // reachable the moment Grounding at its ceiling started cancelling backlash outright: the danger
            // line is decided by the first gate alone, while the figure runs the whole roll including the
            // item's Grounding. Both are correct and the reader is owed the sentence that reconciles them.
            // Only in item context, because a reference figure has no item whose Grounding could explain it.
            if (itemContext && chance <= 0.0) {
                lines.add(tr("cancelled"));
            }
            lines.add(tr("integrity"));
        }
        return lines;
    }

    static String percent(double chance) {
        return String.format(Locale.ROOT, "%.2f%%", chance * 100);
    }
}
