package aetherial.ritual;

import java.util.List;
import java.util.Optional;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import aetherial.block.AltarBlockEntity;
import aetherial.extract.AeExtraction;
import aetherial.extract.AeOverCapExtraction;
import aetherial.extract.OverCapVerdict;
import aetherial.extract.Purse;
import aetherial.structure.ComponentRole;

/**
 * Section 5's over-cap ritual, staged: the stake is paid across the ritual and the roll lands at its end.
 *
 * <p><b>The odds are fixed at the commit.</b> They are what the screen stated, and section 5 is explicit that the
 * odds a player reads are the odds the server rolls — so they are taken once, from the server's own reading of
 * the room when the ritual began, and not re-read at the end. Taking decoration away mid-ritual does not stop it,
 * because ambience unlocks nothing; it simply does not change a roll that has already been promised.
 */
public final class OverCapRite implements AltarRite {
    private final List<AeExtraction.Candidate> chosen;

    private final double failureChance;

    private final RitualCost cost;

    /** For a selection the verdict has already allowed, in a room with these odds. */
    public OverCapRite(List<AeExtraction.Candidate> chosen, double failureChance) {
        this.chosen = List.copyOf(chosen);
        this.failureChance = failureChance;
        this.cost = RitualCost.of(AeOverCapExtraction.essenceFor(this.chosen),
            AeOverCapExtraction.experienceFor(this.chosen));
    }

    @Override
    public RitualKind kind() {
        return RitualKind.OVER_CAP_EXTRACTION;
    }

    @Override
    public RitualTiming timing() {
        return RitualTiming.OVER_LEVEL.longer(AeRitualTiming.selection(this.chosen));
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
        OverCapVerdict verdict = AeOverCapExtraction.verdict(level, altar, credited, altar.item(), this.chosen);
        if (verdict.allowed()) {
            return Optional.empty();
        }
        boolean shortOfCurrency = verdict == OverCapVerdict.NOT_ENOUGH_ESSENCE
            || verdict == OverCapVerdict.NOT_ENOUGH_EXPERIENCE;
        return Optional.of(shortOfCurrency ? RitualInterruption.CANNOT_PAY : RitualInterruption.ROOM_CHANGED);
    }

    @Override
    public RiteOutcome complete(ServerLevel level, AltarBlockEntity altar, RitualParty party) {
        AeExtraction.Candidate candidate = this.chosen.getFirst();
        AeOverCapExtraction.Result result =
            AeOverCapExtraction.complete(level, altar, altar.item(), candidate, this.failureChance, party.purse().isFree());
        if (!result.succeeded()) {
            return RiteOutcome.failed("message.aetherial.ritual.failed");
        }
        altar.itemContainer().setChanged();
        return RiteOutcome.succeeded("message.aetherial.ritual.succeeded", List.of(aetherial.rune.AeRunes.carrier(
            candidate.enchantment(), candidate.level())));
    }

    @Override
    public ComponentRole focus() {
        return ComponentRole.BRAZIER;
    }
}
