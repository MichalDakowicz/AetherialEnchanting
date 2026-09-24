package aetherial.block;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import aetherial.registry.AeBlockEntities;
import aetherial.registry.AeItems;

/** Four reagent bins. Stock stays in the bin until a flight actually lands, so an interrupted flight loses nothing. */
public class RitualStorageBlockEntity extends BlockEntity {
    public static final int FLIGHT_TICKS = 30;
    private final ItemStack[] stored = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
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
        for (int slot = 0; slot < 4; slot++) if (stack.is(itemAt(slot))) return slot;
        return -1;
    }

    public ItemStack stored(int slot) {
        return this.stored[slot];
    }

    public int available(int slot) {
        int reserved = this.flights.stream().filter(flight -> flight.slot() == slot)
            .mapToInt(Flight::count).sum();
        return this.stored[slot].getCount() - reserved;
    }

    public int insert(ItemStack offered) {
        int slot = slotOf(offered);
        if (slot < 0) return 0;
        if (!this.stored[slot].isEmpty() && !ItemStack.isSameItemSameComponents(this.stored[slot], offered)) {
            return 0;
        }
        int accepted = Math.min(offered.getCount(), offered.getMaxStackSize() - this.stored[slot].getCount());
        if (accepted <= 0) return 0;
        if (this.stored[slot].isEmpty()) this.stored[slot] = offered.copyWithCount(accepted);
        else this.stored[slot].grow(accepted);
        this.changed();
        return accepted;
    }

    public ItemStack withdraw(int slot) {
        if (this.available(slot) <= 0) return ItemStack.EMPTY;
        ItemStack taken = this.stored[slot].copyWithCount(this.available(slot));
        this.stored[slot].shrink(taken.getCount());
        this.changed();
        return taken;
    }

    /**
     * Takes up to {@code count} of one reagent out of the unreserved stock, for a use that spends it on the spot —
     * the enchanting page's lapis. A reagent already flying to a pedestal is never taken from under its flight.
     *
     * @return how many came out.
     */
    public int take(int slot, int count) {
        int taken = Math.min(Math.max(0, count), this.available(slot));
        if (taken > 0) {
            this.stored[slot].shrink(taken);
            this.changed();
        }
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

    public void launch(int slot, int count, BlockPos destination, long startsAt) {
        if (count < 1 || count > this.available(slot)) throw new IllegalArgumentException("reagent not available");
        this.flights.add(new Flight(slot, count, destination.immutable(), startsAt));
        this.changed();
    }

    public static Vec3 flightPosition(BlockPos source, Flight flight, double time) {
        double t = Math.clamp((time - flight.startsAt()) / FLIGHT_TICKS, 0.0, 1.0);
        double x = source.getX() + 0.5 + (flight.destination().getX() - source.getX()) * t;
        double z = source.getZ() + 0.5 + (flight.destination().getZ() - source.getZ()) * t;
        double y = source.getY() + 1.15 + (flight.destination().getY() - source.getY() - 0.1) * t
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
        for (Iterator<Flight> it = storage.flights.iterator(); it.hasNext();) {
            Flight flight = it.next();
            if (now < flight.startsAt() + FLIGHT_TICKS) continue;
            if (level instanceof ServerLevel server && server.isLoaded(flight.destination())
                    && level.getBlockEntity(flight.destination()) instanceof PedestalBlockEntity pedestal
                    && storage.stored[flight.slot()].getCount() >= flight.count()
                    && (pedestal.isEmpty() || ItemStack.isSameItemSameComponents(
                        pedestal.offering(), storage.stored[flight.slot()]))
                    && pedestal.offering().getCount() + flight.count() <= itemAt(flight.slot()).getDefaultMaxStackSize()) {
                ItemStack delivered = pedestal.isEmpty() ? storage.stored[flight.slot()].copyWithCount(flight.count())
                    : pedestal.offering().copyWithCount(pedestal.offering().getCount() + flight.count());
                storage.stored[flight.slot()].shrink(flight.count());
                pedestal.setOffering(delivered);
            }
            // A blocked destination simply leaves the reserved items in storage for another attempt.
            it.remove();
            changed = true;
        }
        if (changed) storage.changed();
    }

    private void changed() {
        this.setChanged();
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
        for (int slot = 0; slot < 4; slot++) {
            if (!this.stored[slot].isEmpty()) output.store("stored_" + slot, ItemStack.CODEC, this.stored[slot]);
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
        for (int slot = 0; slot < 4; slot++) {
            this.stored[slot] = input.read("stored_" + slot, ItemStack.CODEC).orElse(ItemStack.EMPTY);
        }
        this.flights.clear();
        for (int index = 0; index < Math.min(64, input.getIntOr("flights", 0)); index++) {
            int slot = input.getIntOr("flight_slot_" + index, -1);
            int count = input.getIntOr("flight_count_" + index, 0);
            if (slot < 0 || slot >= 4 || count < 1 || count > 64) continue;
            this.flights.add(new Flight(slot, count,
                BlockPos.of(input.getLongOr("flight_dest_" + index, 0)),
                input.getLongOr("flight_start_" + index, 0)));
        }
    }
}
