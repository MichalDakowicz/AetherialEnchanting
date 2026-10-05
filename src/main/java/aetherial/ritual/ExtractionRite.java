package aetherial.ritual;

import java.util.List;
import java.util.Optional;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import aetherial.block.AltarBlockEntity;
import aetherial.extract.AeExtraction;
import aetherial.extract.ExtractionCost;
import aetherial.extract.ExtractionVerdict;
import aetherial.extract.Purse;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.structure.ComponentRole;

/** Section 5's ordinary extraction, staged: the enchantments leave the item at the end, onto books. */
public final class ExtractionRite implements AltarRite {
    private final List<AeExtraction.Candidate> chosen;

    private final RitualCost cost;

    /** For a selection the verdict has already allowed. */
    public ExtractionRite(List<AeExtraction.Candidate> chosen) {
        this.chosen = List.copyOf(chosen);
        int[] levels = this.chosen.stream().mapToInt(AeExtraction.Candidate::level).toArray();
        this.cost = RitualCost.of(ExtractionCost.essenceForAll(levels), AeExtraction.experienceFor(this.chosen));
    }

    @Override
    public RitualKind kind() {
        return RitualKind.EXTRACTION;
    }

    @Override
    public RitualTiming timing() {
        return AeRitualTiming.selection(this.chosen);
    }

    @Override
    public RitualMotif motif() {
        return this.motifs().stream().findFirst().orElse(RitualMotif.NONE);
    }

    @Override
    public List<RitualMotif> motifs() {
        return RitualMotif.selection(this.chosen.stream()
            .map(c -> c.enchantment().unwrapKey().orElseThrow().identifier().toString()).toList());
    }

    @Override
    public RitualCost cost() {
        return this.cost;
    }

    @Override
    public Optional<RitualInterruption> revalidate(ServerLevel level, AltarBlockEntity altar, Purse credited,
                                                   RitualCost paid) {
        ExtractionVerdict verdict = AeExtraction.verdict(level, altar, credited, altar.item(), this.chosen);
        if (verdict.allowed()) {
            return Optional.empty();
        }
        boolean shortOfCurrency = verdict == ExtractionVerdict.NOT_ENOUGH_ESSENCE
            || verdict == ExtractionVerdict.NOT_ENOUGH_EXPERIENCE;
        return Optional.of(shortOfCurrency ? RitualInterruption.CANNOT_PAY : RitualInterruption.ROOM_CHANGED);
    }

    @Override
    public RiteOutcome complete(ServerLevel level, AltarBlockEntity altar, RitualParty party) {
        int bondedWear = AePhantomMantle.wear(altar.item());
        AeExtraction.complete(level, altar, altar.item(), this.chosen, party.purse().isFree());
        altar.itemContainer().setChanged();
        List<ItemStack> books = this.chosen.stream()
            .map(candidate -> {
                ItemStack book = aetherial.rune.AeRunes.carrier(candidate.enchantment(), candidate.level());
                if (candidate.enchantment().is(AeEnchantments.PHANTOM_MANTLE)) {
                    AePhantomMantle.bind(book, bondedWear);
                }
                return book;
            })
            .toList();
        return RiteOutcome.succeeded("message.aetherial.extraction.succeeded", books);
    }

    @Override
    public ComponentRole focus() {
        return ComponentRole.UNBINDING_STONE;
    }
}
