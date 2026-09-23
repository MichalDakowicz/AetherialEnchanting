package aetherial.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import aetherial.registry.AeBlockEntities;

/** One stack of ordinary books kept beside an altar for extraction rituals. */
public class BookStorageBlockEntity extends BlockEntity {
    private static final String BOOKS_KEY = "books";

    private ItemStack books = ItemStack.EMPTY;

    public BookStorageBlockEntity(BlockPos pos, BlockState state) {
        super(AeBlockEntities.BOOK_STORAGE.get(), pos, state);
    }

    public ItemStack books() {
        return this.books;
    }

    public int count() {
        return this.books.getCount();
    }

    public boolean isEmpty() {
        return this.books.isEmpty();
    }

    /**
     * Adds as many ordinary books as the single stack can hold and returns how many moved.
     *
     * <p>The block intentionally accepts no enchanted books. Those are the transport format that belongs in
     * a player's inventory until it is shift-clicked through the altar into the searchable shelf library.
     */
    public int insert(ItemStack stack) {
        if (!stack.is(Items.BOOK)) {
            return 0;
        }
        if (!this.books.isEmpty() && !ItemStack.isSameItemSameComponents(this.books, stack)) {
            return 0;
        }

        int room = stack.getMaxStackSize() - this.count();
        int moved = Math.min(room, stack.getCount());
        if (moved <= 0) {
            return 0;
        }
        if (this.books.isEmpty()) {
            this.books = stack.copyWithCount(moved);
        } else {
            this.books.grow(moved);
        }
        this.changed();
        return moved;
    }

    /** Consumes exactly this many books, or refuses without changing the stack. */
    public boolean consume(int count) {
        if (count < 0 || count > this.count()) {
            return false;
        }
        if (count == 0) {
            return true;
        }
        this.books.shrink(count);
        if (this.books.isEmpty()) {
            this.books = ItemStack.EMPTY;
        }
        this.changed();
        return true;
    }

    /** Takes the whole stack back out. The block has no menu and empty-hand use is its retrieval gesture. */
    public ItemStack takeAll() {
        ItemStack taken = this.books;
        this.books = ItemStack.EMPTY;
        this.changed();
        return taken;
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
        if (!this.books.isEmpty()) {
            output.store(BOOKS_KEY, ItemStack.CODEC, this.books);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ItemStack loaded = input.read(BOOKS_KEY, ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.books = loaded.is(Items.BOOK) ? loaded : ItemStack.EMPTY;
    }
}
