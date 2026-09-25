package aetherial.block;

import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** A container handler that keeps reagent stock promised to visible flights out of automation. */
public final class RitualStorageResourceHandler extends DelegatingResourceHandler<ItemResource> {
    private final RitualStorageBlockEntity storage;

    public RitualStorageResourceHandler(RitualStorageBlockEntity storage) {
        super(VanillaContainerWrapper.of(storage));
        this.storage = storage;
    }

    @Override
    public int extract(int physicalSlot, ItemResource resource, int amount, TransactionContext transaction) {
        return super.extract(physicalSlot, resource,
            Math.min(amount, this.storage.availableInPhysicalSlot(physicalSlot)), transaction);
    }

    /**
     * Keeps bulk pulls on the same reserved-stock path because the delegating superclass sends its bulk overload
     * directly to the vanilla handler instead of dispatching through this class's indexed override.
     */
    @Override
    public int extract(ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);

        int extracted = 0;
        int size = this.size();
        for (int slot = 0; slot < size && extracted < amount; slot++) {
            extracted += this.extract(slot, resource, amount - extracted, transaction);
        }
        return extracted;
    }
}
