package aetherial.ritual;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import aetherial.block.AltarBlockEntity;
import aetherial.extract.Purse;
import aetherial.structure.AltarScan;

/**
 * A ritual in progress at one altar: section 3's <i>staged over ticks with server-authoritative progress</i>.
 *
 * <p>At every checkpoint, in this order, and the order is the correctness:
 *
 * <ol>
 *   <li><b>Find the payer.</b> Gone means {@link RitualInterruption#PAYER_GONE}.
 *   <li><b>Check the worked item is the one the ritual began on.</b>
 *   <li><b>Ask the operation's verdict again</b>, against a fresh scan of the room, with what was already paid
 *       credited back. A component that went missing stops the ritual <i>before</i> this checkpoint's
 *       instalment, so nothing is paid for a step the room could no longer support.
 *   <li><b>Take this checkpoint's instalment</b>, and draw this checkpoint's share of the offerings.
 *   <li><b>On the last checkpoint, complete</b> — and only then roll, for a ritual that can fail.
 * </ol>
 *
 * <p>Rolling at the end, after the last instalment, is the order section 5 has always required: a roll taken
 * before the price is paid in full is one a player could walk away from on seeing it lose.
 *
 * <p><b>Nothing is saved.</b> A ritual is a few seconds long, and one that is cut short by its chunk unloading or
 * the server stopping ends as an interruption would: the item was never touched, and the part of the price not
 * yet taken was never taken. {@link RitualCost} carries why that needs no refund. Persisting it would mean
 * resuming a ritual whose payer may no longer be in the world, for the sake of a few seconds.
 */
public final class ActiveRitual {
    /** How the ritual ended, when it did. */
    public sealed interface Conclusion {
        record Completed(RiteOutcome outcome) implements Conclusion {}

        record Interrupted(RitualInterruption why) implements Conclusion {}
    }

    private final AltarRite rite;

    private final RitualParty.Resolver payer;

    /** The worked item as it was at the commit. Compared by value, so nothing else may change it meanwhile. */
    private final ItemStack snapshot;

    private final long startedAt;

    private RitualCost paid = RitualCost.FREE;

    /** Where the light streams from, found once. A component removed later stops the ritual anyway. */
    private List<BlockPos> sources;

    public ActiveRitual(AltarRite rite, RitualParty.Resolver payer, ItemStack worked, long startedAt) {
        this.rite = rite;
        this.payer = payer;
        this.snapshot = worked.copy();
        this.startedAt = startedAt;
    }

    public AltarRite rite() {
        return this.rite;
    }

    public RitualKind kind() {
        return this.rite.kind();
    }

    public long startedAt() {
        return this.startedAt;
    }

    /** What has been taken so far. */
    public RitualCost paid() {
        return this.paid;
    }

    /** The party, if they are still in the world — for telling them how an interruption from outside went. */
    public Optional<RitualParty> party(ServerLevel level) {
        return this.payer.resolve(level);
    }

    /** Advances one tick. Empty while it is still running. */
    public Optional<Conclusion> tick(ServerLevel level, AltarBlockEntity altar) {
        long elapsed = level.getGameTime() - this.startedAt;
        RitualKind kind = this.rite.kind();
        if (!kind.isCheckpoint(elapsed)) {
            return Optional.empty();
        }

        Optional<RitualParty> party = this.payer.resolve(level);
        if (party.isEmpty()) {
            return interrupted(RitualInterruption.PAYER_GONE);
        }
        if (!ItemStack.matches(altar.item(), this.snapshot)) {
            return interrupted(RitualInterruption.ITEM_CHANGED);
        }

        // A fresh reading of the room, not the cached one. The cache may be up to SurveyCache.MAX_AGE_TICKS old,
        // which is most of an extraction, and "pull the Brazier out and the ritual stops" has to be true inside
        // the ritual rather than after it. One scan per checkpoint, only while a ritual runs -- see RitualKind.
        altar.invalidateSurvey();

        Purse pockets = party.get().purse();
        Optional<RitualInterruption> broken = this.rite.revalidate(level, altar, credited(pockets), this.paid);
        if (broken.isPresent()) {
            return interrupted(broken.get());
        }

        RitualCost instalment = this.rite.cost().owedBy(elapsed, kind.durationTicks()).minus(this.paid);
        // Skipped when nothing is owed this checkpoint rather than asking for zero: a zero spend on a real player
        // still writes and re-syncs the attachment, once per checkpoint, for nothing.
        boolean owesPurse = instalment.essence() > 0 || instalment.experience() > 0;
        if (owesPurse && !pockets.take(instalment.essence(), instalment.experience())) {
            return interrupted(RitualInterruption.CANNOT_PAY);
        }
        this.rite.consume(level, altar, instalment);
        this.paid = this.paid.plus(instalment);

        if (kind.isFinished(elapsed)) {
            return Optional.of(new Conclusion.Completed(this.rite.complete(level, altar, party.get())));
        }
        this.stream(level, altar.getBlockPos());
        return Optional.empty();
    }

    /**
     * The pockets as they would be had nothing been paid yet.
     *
     * <p>So the verdict's own price check — <i>can this player afford the operation</i> — becomes <i>can they
     * afford the rest of it</i> without the verdict learning that rituals are paid in parts.
     */
    private Purse credited(Purse pockets) {
        return Purse.readOnly(
            saturatingAdd(pockets.essence(), this.paid.essence()),
            saturatingAdd(pockets.experiencePoints(), this.paid.experience()));
    }

    /**
     * Light travelling from the working components to the item, at every checkpoint.
     *
     * <p>{@code ENCHANT} sent with a count of zero is one particle whose offsets are its velocity, and vanilla's
     * enchant particle flies from its origin plus that velocity <i>to</i> its origin — the same trick the
     * enchanting table uses to pull glyphs off its bookshelves. So each is spawned at the item, aimed back at the
     * component it is meant to have come from.
     */
    private void stream(ServerLevel level, BlockPos altar) {
        if (this.sources == null) {
            this.sources = AltarScan.componentsOf(level, altar, this.rite.focus());
        }
        double x = altar.getX() + 0.5;
        double y = altar.getY() + 1.4;
        double z = altar.getZ() + 0.5;
        for (BlockPos source : this.sources) {
            for (int i = 0; i < 4; i++) {
                level.sendParticles(ParticleTypes.ENCHANT, x, y, z, 0,
                    source.getX() + 0.5 - x + level.getRandom().nextFloat() - 0.5,
                    source.getY() + 1.0 - y,
                    source.getZ() + 0.5 - z + level.getRandom().nextFloat() - 0.5,
                    1.0);
            }
        }
    }

    private static Optional<Conclusion> interrupted(RitualInterruption why) {
        return Optional.of(new Conclusion.Interrupted(why));
    }

    private static int saturatingAdd(int a, int b) {
        long sum = (long) a + b;
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }
}
