package aetherial.ritual;

import java.util.List;
import java.util.Optional;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import aetherial.block.AltarBlockEntity;
import aetherial.enchant.AePhantomMantle;
import aetherial.extract.Purse;
import aetherial.repair.AeAltarRepair;
import aetherial.structure.ComponentRole;

/** Essence is staged; materials move once, with the repair, so interruption cannot produce a free item. */
public final class RepairRite implements AltarRite {
    private final AeAltarRepair.Quote quote;
    private final RitualCost cost;

    public RepairRite(AeAltarRepair.Quote quote) {
        if (!quote.allowed()) throw new IllegalArgumentException("repair quote must be allowed");
        this.quote = quote;
        this.cost = RitualCost.of(quote.essence(), 0);
    }

    @Override
    public RitualKind kind() {
        return RitualKind.REPAIR;
    }

    @Override
    public RitualCost cost() {
        return this.cost;
    }

    @Override
    public Optional<RitualInterruption> revalidate(ServerLevel level, AltarBlockEntity altar, Purse credited,
                                                   RitualCost paid) {
        if (credited.isFree()) return altar.survey(level).has(ComponentRole.PEDESTAL) ? Optional.empty()
            : Optional.of(RitualInterruption.ROOM_CHANGED);
        if (credited.essence() < this.cost.essence()) return Optional.of(RitualInterruption.CANNOT_PAY);
        if (!AeAltarRepair.materialsStillPresent(level, altar.getBlockPos(), this.quote)) {
            return Optional.of(RitualInterruption.ROOM_CHANGED);
        }
        return Optional.empty();
    }

    @Override
    public RiteOutcome complete(ServerLevel level, AltarBlockEntity altar, RitualParty party) {
        if (!party.purse().isFree()) AeAltarRepair.consume(level, this.quote);
        ItemStack repaired = altar.item();
        if (this.quote.pool() == AeAltarRepair.Pool.WINGS) {
            AePhantomMantle.repair(repaired, this.quote.restored());
        } else {
            repaired.setDamageValue(Math.max(0, repaired.getDamageValue() - this.quote.restored()));
        }
        altar.itemContainer().setChanged();
        return RiteOutcome.succeeded("message.aetherial.repair.succeeded", List.of());
    }

    @Override
    public ComponentRole focus() {
        return ComponentRole.PEDESTAL;
    }
}
