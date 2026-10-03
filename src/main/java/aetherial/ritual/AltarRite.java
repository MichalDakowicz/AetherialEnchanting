package aetherial.ritual;

import java.util.Optional;

import net.minecraft.server.level.ServerLevel;

import aetherial.block.AltarBlockEntity;
import aetherial.extract.Purse;
import aetherial.structure.ComponentRole;

/**
 * One altar operation, decided and priced at the commit, waiting to be performed over time.
 *
 * <p>Each of the four operations already had a {@code perform} that decided, charged and wrote in one call. Section
 * 3 splits that across the ritual's length, so a rite is the same operation cut at its two natural joints: what it
 * must <i>keep</i> being true while the price is paid, and what it <i>does</i> once the price is paid in full.
 * The price itself is a {@link RitualCost}, and {@link ActiveRitual} is what takes it in instalments.
 *
 * <p><b>Revalidation asks the operation's own verdict again</b>, with what has already been paid credited back to
 * the player's pockets. That is the whole of "a required component was removed": whatever the verdict needs — a
 * Brazier, an Unbinding Stone, the pedestals' offerings, a shelf's room, a blank book — it needs throughout, and
 * the sentence the screen would show for its absence is the reason the ritual stopped. A second list of "what
 * counts as required" beside the verdict would be two rules that disagree on their first edge case.
 */
public interface AltarRite {
    RitualKind kind();

    default RitualTiming timing() {
        return RitualTiming.forKind(this.kind());
    }

    /** The full price, fixed at the commit. */
    RitualCost cost();

    /**
     * Whether the operation would still be allowed now, as the ritual reaches a checkpoint.
     *
     * @param credited the player's pockets with everything already paid added back, so the verdict's price check
     *                 asks whether they can cover the <i>rest</i> of the price rather than all of it again.
     * @param paid     what has been paid so far, for a rite whose verdict counts offerings the ritual has already
     *                 drawn off the pedestals.
     */
    Optional<RitualInterruption> revalidate(ServerLevel level, AltarBlockEntity altar, Purse credited,
                                            RitualCost paid);

    /**
     * Draws this checkpoint's share of the offerings off the room. The purse's share is taken by the ritual; this
     * is for the reagents only a rite knows where to find. Called only after {@link #revalidate} has passed.
     */
    default void consume(ServerLevel level, AltarBlockEntity altar, RitualCost instalment) {}

    /**
     * Does the operation, once the whole price is paid. Rolls, for a rite that can fail.
     *
     * @param party who the ritual is for, found on this very tick — the last instalment was just charged to them.
     */
    RiteOutcome complete(ServerLevel level, AltarBlockEntity altar, RitualParty party);

    /** Which components the light streams from while it runs — the ones doing the work. */
    ComponentRole focus();

    default RitualScene scene() {
        return RitualScene.forKind(this.kind());
    }

    default RitualMotif motif() {
        return RitualMotif.NONE;
    }

    default java.util.List<RitualMotif> motifs() {
        return java.util.List.of(this.motif());
    }

    /** The server chooses anchors once; clients never rescan or invent source components. */
    default java.util.List<net.minecraft.core.BlockPos> visualSources(ServerLevel level, AltarBlockEntity altar) {
        return aetherial.structure.AltarScan.componentsOf(level, altar.getBlockPos(), this.focus())
            .stream().limit(12).toList();
    }
}
