package aetherial.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import aetherial.registry.AeBlockEntities;

/** One visible offering in the room. The altar reads these only when a player asks it to inscribe. */
public class PedestalBlockEntity extends BlockEntity {
    private ItemStack offering = ItemStack.EMPTY;

    public PedestalBlockEntity(BlockPos pos, BlockState state) {
        super(AeBlockEntities.PEDESTAL.get(), pos, state);
    }

    public ItemStack offering() {
        return this.offering;
    }

    public boolean isEmpty() {
        return this.offering.isEmpty();
    }

    public void setOffering(ItemStack stack) {
        this.offering = stack.copy();
        this.changed();
    }

    public ItemStack takeOffering() {
        ItemStack taken = this.offering;
        this.offering = ItemStack.EMPTY;
        this.changed();
        return taken;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel server) {
            Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), this.offering);
        }
    }

    public void consume(int count) {
        if (count < 0 || count > this.offering.getCount()) {
            throw new IllegalArgumentException("pedestal has fewer offerings than the ritual requested");
        }
        this.offering.shrink(count);
        this.changed();
    }

    private void changed() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(),
                Block.UPDATE_CLIENTS);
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
        if (!this.offering.isEmpty()) {
            output.store("offering", ItemStack.CODEC, this.offering);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.offering = input.read("offering", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }
}
