package aetherial.block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import aetherial.registry.AeBlockEntities;
import aetherial.registry.AeItems;
import aetherial.menu.RitualStorageMenu;

/** Four reagent categories with four physical stacks each. Stock stays in the bin until a flight actually lands. */
public class RitualStorageBlockEntity extends BaseContainerBlockEntity {
    public static final int FLIGHT_TICKS = 30;
    public static final int CATEGORY_COUNT = 4;
    public static final int SLOTS_PER_CATEGORY = 4;
    public static final int PHYSICAL_SLOT_COUNT = CATEGORY_COUNT * SLOTS_PER_CATEGORY;
    private static final int INVENTORY_VERSION = 1;
    private NonNullList<ItemStack> stored = NonNullList.withSize(PHYSICAL_SLOT_COUNT, ItemStack.EMPTY);
    private final List<Flight> flights = new ArrayList<>();

    public record Flight(int slot, int count, BlockPos destination, long startsAt) {}

    public RitualStorageBlockEntity(BlockPos pos, BlockState state) {
        super(AeBlockEntities.RITUAL_STORAGE.get(), pos, state);
    }

    public static Item itemAt(int slot) {
        return switch (slot) {
            case 0 -> Items.LAPIS_LAZULI;
            case 1 -> Items.AMETHYST_SHARD;
            case 2 -> Items.DIAMOND;
            case 3 -> AeItems.AETHERIAL_TOME.get();
            default -> throw new IllegalArgumentException("unknown reagent slot");
        };
    }

    public static int slotOf(ItemStack stack) {
        for (int slot = 0; slot < CATEGORY_COUNT; slot++) if (stack.is(itemAt(slot))) return slot;
        return -1;
    }

    /** A copy of one actual inventory slot, so callers cannot change stock without respecting reservations. */
    public ItemStack storedAt(int physicalSlot) {
        this.checkPhysicalSlot(physicalSlot);
        return this.stored.get(physicalSlot).copy();
    }

    /** Items in a physical slot that are not promised to a flight. */
    public int availableInPhysicalSlot(int physicalSlot) {
        this.checkPhysicalSlot(physicalSlot);
        int reserved = 0;
        for (int[] flight : this.flightAllocations()) reserved += flight[physicalSlot];
        return this.stored.get(physicalSlot).getCount() - reserved;
    }

    /** Category-level item view kept for the altar and existing callers; use storedCount() and available() for counts. */
    public ItemStack stored(int slot) {
        this.checkCategory(slot);
        for (int physicalSlot : this.physicalSlots(slot)) {
            ItemStack stack = this.stored.get(physicalSlot);
            if (stack.isEmpty()) continue;
            return stack.copy();
        }
        return ItemStack.EMPTY;
    }

    /** Total stock in one category, including the units currently reserved for flights. */
    public int storedCount(int category) {
        this.checkCategory(category);
        int count = 0;
        for (int physicalSlot : this.physicalSlots(category)) count += this.stored.get(physicalSlot).getCount();
        return count;
    }

    /** Physical stock totals, including flights that have not landed; empty categories have no drawer field. */
    public int[] displayStockCounts() {
        int[] counts = new int[CATEGORY_COUNT];
        for (int category = 0; category < counts.length; category++) {
            counts[category] = this.storedCount(category);
        }
        return counts;
    }

    public int available(int slot) {
        this.checkCategory(slot);
        int available = 0;
        for (int physicalSlot : this.physicalSlots(slot)) {
            available += this.availableInPhysicalSlot(physicalSlot);
        }
        return available;
    }

    public int insert(ItemStack offered) {
        int slot = slotOf(offered);
        if (slot < 0) return 0;
        for (int physicalSlot : this.physicalSlots(slot)) {
            ItemStack existing = this.stored.get(physicalSlot);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, offered)) return 0;
        }
        int remaining = offered.getCount();
        for (int physicalSlot : this.physicalSlots(slot)) {
            ItemStack existing = this.stored.get(physicalSlot);
            if (existing.isEmpty() || existing.getCount() >= existing.getMaxStackSize()) continue;
            int moved = Math.min(remaining, existing.getMaxStackSize() - existing.getCount());
            existing.grow(moved);
            remaining -= moved;
            if (remaining == 0) break;
        }
        for (int physicalSlot : this.physicalSlots(slot)) {
            if (remaining == 0) break;
            if (!this.stored.get(physicalSlot).isEmpty()) continue;
            int moved = Math.min(remaining, offered.getMaxStackSize());
            this.stored.set(physicalSlot, offered.copyWithCount(moved));
            remaining -= moved;
        }
        int accepted = offered.getCount() - remaining;
        if (accepted > 0) this.changed();
        return accepted;
    }

    public ItemStack withdraw(int slot) {
        this.checkCategory(slot);
        for (int physicalSlot : this.physicalSlots(slot)) {
            int available = this.availableInPhysicalSlot(physicalSlot);
            if (available <= 0) continue;
            ItemStack taken = this.stored.get(physicalSlot).copyWithCount(available);
            this.stored.get(physicalSlot).shrink(available);
            this.changed();
            return taken;
        }
        return ItemStack.EMPTY;
    }

    /**
     * Takes up to {@code count} of one reagent out of the unreserved stock, for a use that spends it on the spot —
     * the enchanting page's lapis. A reagent already flying to a pedestal is never taken from under its flight.
     *
     * @return how many came out.
     */
    public int take(int slot, int count) {
        this.checkCategory(slot);
        int remaining = Math.min(Math.max(0, count), this.available(slot));
        int taken = remaining;
        for (int physicalSlot : this.physicalSlots(slot)) {
            if (remaining == 0) break;
            int moved = Math.min(remaining, this.availableInPhysicalSlot(physicalSlot));
            if (moved <= 0) continue;
            this.stored.get(physicalSlot).shrink(moved);
            remaining -= moved;
        }
        if (taken > 0) this.changed();
        return taken;
    }

    public List<ItemStack> drops() {
        List<ItemStack> drops = new ArrayList<>();
        for (ItemStack stack : this.stored) if (!stack.isEmpty()) drops.add(stack.copy());
        return drops;
    }

    public List<Flight> flights() {
        return List.copyOf(this.flights);
    }

    @Override
    public int getContainerSize() {
        return PHYSICAL_SLOT_COUNT;
    }

    @Override
    public ItemStack getItem(int physicalSlot) {
        this.checkPhysicalSlot(physicalSlot);
        return this.stored.get(physicalSlot);
    }

    @Override
    public ItemStack removeItem(int physicalSlot, int count) {
        this.checkPhysicalSlot(physicalSlot);
        int takenCount = Math.min(Math.max(0, count), this.availableInPhysicalSlot(physicalSlot));
        if (takenCount == 0) return ItemStack.EMPTY;
        ItemStack taken = this.stored.get(physicalSlot).copyWithCount(takenCount);
        this.stored.get(physicalSlot).shrink(takenCount);
        this.changed();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int physicalSlot) {
        this.checkPhysicalSlot(physicalSlot);
        int takenCount = this.availableInPhysicalSlot(physicalSlot);
        if (takenCount == 0) return ItemStack.EMPTY;
        ItemStack taken = this.stored.get(physicalSlot).copyWithCount(takenCount);
        this.stored.get(physicalSlot).shrink(takenCount);
        return taken;
    }

    @Override
    public void setItem(int physicalSlot, ItemStack stack) {
        this.setItem(physicalSlot, stack, false);
    }

    @Override
    public void setItem(int physicalSlot, ItemStack stack, boolean insideTransaction) {
        this.checkPhysicalSlot(physicalSlot);
        int reserved = this.stored.get(physicalSlot).getCount() - this.availableInPhysicalSlot(physicalSlot);
        if (stack.isEmpty()) {
            if (reserved > 0) return;
            this.stored.set(physicalSlot, ItemStack.EMPTY);
        } else {
            if (!this.canPlaceItem(physicalSlot, stack)) return;
            ItemStack current = this.stored.get(physicalSlot);
            if (reserved > 0 && (!ItemStack.isSameItemSameComponents(current, stack)
                    || stack.getCount() < reserved)) return;
            ItemStack placed = stack.copy();
            placed.limitSize(this.getMaxStackSize(placed));
            if (placed.getCount() < reserved) return;
            this.stored.set(physicalSlot, placed);
        }
        if (!insideTransaction) this.changed();
    }

    @Override
    public boolean canPlaceItem(int physicalSlot, ItemStack stack) {
        if (physicalSlot < 0 || physicalSlot >= PHYSICAL_SLOT_COUNT) return false;
        if (stack.isEmpty()) return true;
        int category = this.categoryOf(physicalSlot);
        if (!stack.is(itemAt(category))) return false;
        for (int slot : this.physicalSlots(category)) {
            ItemStack existing = this.stored.get(slot);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) return false;
        }
        ItemStack current = this.stored.get(physicalSlot);
        int reserved = current.getCount() - this.availableInPhysicalSlot(physicalSlot);
        return reserved == 0 || ItemStack.isSameItemSameComponents(current, stack);
    }

    @Override
    public void clearContent() {
        boolean changed = false;
        for (int physicalSlot = 0; physicalSlot < PHYSICAL_SLOT_COUNT; physicalSlot++) {
            int available = this.availableInPhysicalSlot(physicalSlot);
            if (available <= 0) continue;
            this.stored.get(physicalSlot).shrink(available);
            changed = true;
        }
        if (changed) this.changed();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.aetherial.ritual_storage");
    }

    @Override
    protected @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        if (this.level == null) return null;
        return new RitualStorageMenu(containerId, inventory, this, this.worldPosition);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.worldPosition);
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.stored;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.stored = NonNullList.withSize(PHYSICAL_SLOT_COUNT, ItemStack.EMPTY);
        for (int physicalSlot = 0; physicalSlot < Math.min(items.size(), PHYSICAL_SLOT_COUNT); physicalSlot++) {
            this.loadPhysicalStack(physicalSlot, items.get(physicalSlot));
        }
    }

    public void launch(int slot, int count, BlockPos destination, long startsAt) {
        this.checkCategory(slot);
        if (count < 1 || count > this.available(slot)) throw new IllegalArgumentException("reagent not available");
        this.flights.add(new Flight(slot, count, destination.immutable(), startsAt));
        this.changed();
    }

    public static Vec3 flightPosition(BlockPos source, Flight flight, double time) {
        double t = Math.clamp((time - flight.startsAt()) / FLIGHT_TICKS, 0.0, 1.0);
        double x = source.getX() + 0.5 + (flight.destination().getX() - source.getX()) * t;
        double z = source.getZ() + 0.5 + (flight.destination().getZ() - source.getZ()) * t;
        // Start inside the cavity so offerings emerge through the opening instead of popping above the rim.
        double y = source.getY() + 0.65 + (flight.destination().getY() - source.getY() + 0.4) * t
            + Math.sin(Math.PI * t) * 1.2;
        return new Vec3(x, y, z);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RitualStorageBlockEntity storage) {
        if (storage.flights.isEmpty()) return;
        long now = level.getGameTime();
        if (level.isClientSide()) {
            for (Flight flight : storage.flights) {
                if (now < flight.startsAt() || now >= flight.startsAt() + FLIGHT_TICKS) continue;
                Vec3 p = flightPosition(pos, flight, now);
                level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0.01, 0);
            }
            return;
        }
        boolean changed = false;
        for (int index = 0; index < storage.flights.size();) {
            Flight flight = storage.flights.get(index);
            if (now < flight.startsAt() + FLIGHT_TICKS) {
                index++;
                continue;
            }
            int[] allocation = storage.allocationForFlight(index);
            int allocated = Arrays.stream(allocation).sum();
            if (level instanceof ServerLevel server && server.isLoaded(flight.destination())
                    && level.getBlockEntity(flight.destination()) instanceof PedestalBlockEntity pedestal
                    && allocated == flight.count()
                    && (pedestal.isEmpty() || ItemStack.isSameItemSameComponents(
                        pedestal.offering(), storage.stored(flight.slot())))
                    && pedestal.offering().getCount() + flight.count()
                        <= itemAt(flight.slot()).getDefaultMaxStackSize()) {
                ItemStack exemplar = storage.stored(flight.slot());
                ItemStack delivered = pedestal.isEmpty() ? exemplar.copyWithCount(flight.count())
                    : pedestal.offering().copyWithCount(pedestal.offering().getCount() + flight.count());
                for (int physicalSlot : storage.physicalSlots(flight.slot())) {
                    int moved = allocation[physicalSlot];
                    if (moved > 0) storage.stored.get(physicalSlot).shrink(moved);
                }
                pedestal.setOffering(delivered);
            }
            // A blocked destination simply leaves the reserved items in storage for another attempt.
            storage.flights.remove(index);
            changed = true;
        }
        if (changed) storage.changed();
    }

    private void changed() {
        this.setChanged();
    }

    /**
     * Automation commits call setChanged directly, bypassing the ordinary insert/withdraw helpers. Sending
     * the update here keeps the front's sprites and counts current for hoppers as well as menu interactions.
     */
    @Override
    public void setChanged() {
        super.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("inventory_version", INVENTORY_VERSION);
        for (int physicalSlot = 0; physicalSlot < PHYSICAL_SLOT_COUNT; physicalSlot++) {
            if (!this.stored.get(physicalSlot).isEmpty()) {
                output.store("physical_" + physicalSlot, ItemStack.CODEC, this.stored.get(physicalSlot));
            }
        }
        output.putInt("flights", this.flights.size());
        for (int index = 0; index < this.flights.size(); index++) {
            Flight flight = this.flights.get(index);
            output.putInt("flight_slot_" + index, flight.slot());
            output.putInt("flight_count_" + index, flight.count());
            output.putLong("flight_dest_" + index, flight.destination().asLong());
            output.putLong("flight_start_" + index, flight.startsAt());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = NonNullList.withSize(PHYSICAL_SLOT_COUNT, ItemStack.EMPTY);
        if (input.getIntOr("inventory_version", 0) >= INVENTORY_VERSION) {
            for (int physicalSlot = 0; physicalSlot < PHYSICAL_SLOT_COUNT; physicalSlot++) {
                ItemStack stack = input.read("physical_" + physicalSlot, ItemStack.CODEC).orElse(ItemStack.EMPTY);
                this.loadPhysicalStack(physicalSlot, stack);
            }
        } else {
            // Old saves had exactly one category stack under stored_0…stored_3; it becomes the first physical slot.
            for (int category = 0; category < CATEGORY_COUNT; category++) {
                ItemStack stack = input.read("stored_" + category, ItemStack.CODEC).orElse(ItemStack.EMPTY);
                this.loadPhysicalStack(this.firstPhysicalSlot(category), stack);
            }
        }
        this.flights.clear();
        for (int index = 0; index < Math.min(64, input.getIntOr("flights", 0)); index++) {
            int slot = input.getIntOr("flight_slot_" + index, -1);
            int count = input.getIntOr("flight_count_" + index, 0);
            if (slot < 0 || slot >= CATEGORY_COUNT || count < 1 || count > this.available(slot)) continue;
            this.flights.add(new Flight(slot, count,
                BlockPos.of(input.getLongOr("flight_dest_" + index, 0)),
                input.getLongOr("flight_start_" + index, 0)));
        }
    }

    private void loadPhysicalStack(int physicalSlot, ItemStack stack) {
        if (stack.isEmpty() || !stack.is(itemAt(this.categoryOf(physicalSlot)))) return;
        int category = this.categoryOf(physicalSlot);
        for (int slot : this.physicalSlots(category)) {
            if (!this.stored.get(slot).isEmpty()
                    && !ItemStack.isSameItemSameComponents(this.stored.get(slot), stack)) return;
        }
        this.stored.set(physicalSlot, stack);
    }

    private int[][] flightAllocations() {
        int[][] allocation = new int[this.flights.size()][PHYSICAL_SLOT_COUNT];
        int[] reserved = new int[PHYSICAL_SLOT_COUNT];
        for (int flightIndex = 0; flightIndex < this.flights.size(); flightIndex++) {
            Flight flight = this.flights.get(flightIndex);
            int remaining = flight.count();
            for (int physicalSlot : this.physicalSlots(flight.slot())) {
                int available = this.stored.get(physicalSlot).getCount() - reserved[physicalSlot];
                int moved = Math.min(remaining, Math.max(0, available));
                allocation[flightIndex][physicalSlot] = moved;
                reserved[physicalSlot] += moved;
                remaining -= moved;
                if (remaining == 0) break;
            }
        }
        return allocation;
    }

    private int[] allocationForFlight(int index) {
        return this.flightAllocations()[index];
    }

    private void checkCategory(int category) {
        if (category < 0 || category >= CATEGORY_COUNT) throw new IllegalArgumentException("unknown reagent category");
    }

    private void checkPhysicalSlot(int physicalSlot) {
        if (physicalSlot < 0 || physicalSlot >= PHYSICAL_SLOT_COUNT) {
            throw new IllegalArgumentException("unknown physical storage slot");
        }
    }

    private int categoryOf(int physicalSlot) {
        this.checkPhysicalSlot(physicalSlot);
        return physicalSlot / SLOTS_PER_CATEGORY;
    }

    private int firstPhysicalSlot(int category) {
        this.checkCategory(category);
        return category * SLOTS_PER_CATEGORY;
    }

    private int[] physicalSlots(int category) {
        int first = this.firstPhysicalSlot(category);
        return new int[] {first, first + 1, first + 2, first + 3};
    }
}
