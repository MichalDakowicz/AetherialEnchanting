package aetherial.ritual;

import java.util.List;
import java.util.Optional;

import net.minecraft.server.level.ServerLevel;

import aetherial.block.AltarBlockEntity;
import aetherial.curse.AeCurseRemoval;
import aetherial.curse.CurseFate;
import aetherial.curse.CurseRemoval;
import aetherial.curse.CurseVerdict;
import aetherial.extract.AeExtraction;
import aetherial.extract.Purse;
import aetherial.structure.ComponentRole;

/**
 * Section 6's purge, staged: the price is paid across the ritual, and both rolls land at its end.
 *
 * <p>The Obelisk count is fixed at the commit, for the reason {@link OverCapRite} fixes its odds: the lock
 * warning the player read is the one the dice are thrown against. Pulling every Obelisk out still stops the
 * ritual, because the verdict needs one; pulling one of several does not change the stated odds.
 */
public final class CurseRite implements AltarRite {
    private final List<AeExtraction.Candidate> chosen;

    private final CurseFate fate;

    private final int obeliskSteps;

    public CurseRite(List<AeExtraction.Candidate> chosen, CurseFate fate, int obeliskSteps) {
        this.chosen = List.copyOf(chosen);
        this.fate = fate;
        this.obeliskSteps = obeliskSteps;
    }

    @Override
    public RitualKind kind() {
        return RitualKind.CURSE_REMOVAL;
    }

    @Override
    public RitualTiming timing() {
        return AeRitualTiming.selection(this.chosen);
    }

    @Override
    public List<RitualMotif> motifs() {
        return RitualMotif.selection(this.chosen.stream()
            .map(c -> c.enchantment().unwrapKey().orElseThrow().identifier().toString()).toList());
    }

    @Override
    public RitualCost cost() {
        return RitualCost.of(CurseRemoval.ESSENCE, CurseRemoval.EXPERIENCE);
    }

    @Override
    public Optional<RitualInterruption> revalidate(ServerLevel level, AltarBlockEntity altar, Purse credited,
                                                   RitualCost paid) {
        CurseVerdict verdict =
            AeCurseRemoval.verdict(level, altar, credited, altar.item(), this.chosen, this.fate);
        if (verdict.allowed()) {
            return Optional.empty();
        }
        boolean shortOfCurrency = verdict == CurseVerdict.NOT_ENOUGH_ESSENCE
            || verdict == CurseVerdict.NOT_ENOUGH_EXPERIENCE;
        return Optional.of(shortOfCurrency ? RitualInterruption.CANNOT_PAY : RitualInterruption.ROOM_CHANGED);
    }

    @Override
    public RiteOutcome complete(ServerLevel level, AltarBlockEntity altar, RitualParty party) {
        AeCurseRemoval.Result result = AeCurseRemoval.complete(level, altar, altar.item(),
            this.chosen.getFirst(), this.fate, this.obeliskSteps, party.purse().isFree());

        // A lock dirties the item as surely as a success does: nothing came off, but something was written.
        if (result.succeeded() || result.locked()) {
            altar.itemContainer().setChanged();
        }
        if (!result.succeeded()) {
            return result.locked()
                ? RiteOutcome.locked("message.aetherial.curse.locked")
                : RiteOutcome.failed("message.aetherial.curse.resisted");
        }
        String key = switch (this.fate) {
            case TO_LIBRARY -> "message.aetherial.curse.filed";
            case TO_BOOK -> "message.aetherial.curse.booked";
            case DESTROYED -> "message.aetherial.curse.destroyed";
        };
        return RiteOutcome.succeeded(key, result.minted().isEmpty() ? List.of() : List.of(result.minted()));
    }

    @Override
    public ComponentRole focus() {
        return ComponentRole.WARDING_OBELISK;
    }
}
