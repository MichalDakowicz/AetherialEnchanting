package aetherial.ritual;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import aetherial.extract.AeExtraction;

/** Registry bridge: inspect the actual chosen level, never an unrelated enchantment on the target item. */
public final class AeRitualTiming {
    private AeRitualTiming() {}

    public static RitualTiming of(Holder<Enchantment> enchantment, int level) {
        return enchantment.unwrapKey().map(key -> RitualTiming.forEnchantment(key.identifier().getNamespace(),
            key.identifier().getPath(), level, enchantment.value().getMaxLevel())).orElse(RitualTiming.STANDARD);
    }

    public static RitualTiming selection(List<AeExtraction.Candidate> chosen) {
        return chosen.stream().map(candidate -> of(candidate.enchantment(), candidate.level()))
            .reduce(RitualTiming.STANDARD, RitualTiming::longer);
    }
}
