package aetherial.block;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import aetherial.registry.AeBlockEntities;
import aetherial.menu.BookStorageMenu;

/** Four inventory slots of ordinary books kept beside an altar for extraction rituals. */
public class BookStorageBlockEntity extends BaseContainerBlockEntity {
    public static final int SLOT_COUNT = 4;
    private static final String BOOKS_KEY = "books";
    private static final Component DEFAULT_NAME = Component.translatable("block.aetherial.book_storage");

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);

    public BookStorageBlockEntity(BlockPos pos, BlockState state) {
        super(AeBlockEntities.BOOK_STORAGE.get(), pos, state);
    }

    public int count() {
        return this.count(net.minecraft.world.item.Items.BOOK);
    }

    public int count(net.minecraft.world.item.Item item) {
        int count = 0;
        for (ItemStack stack : this.items) {
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    /**
     * Adds ordinary books across the available slots and returns how many moved.
     *
     * <p>The block intentionally accepts no enchanted books. Those are the transport format that belongs in
     * a player's inventory until it is shift-clicked through the altar into the searchable shelf library.
     */
    public int insert(ItemStack stack) {
        if (stack.isEmpty() || !isBlankCarrier(stack)) {
            return 0;
        }
        int moved = this.insertIntoSlots(this.items, stack);
        if (moved > 0) this.setChanged();
        return moved;
    }

    /** Consumes exactly this many books, or refuses without changing the stack. */
    public boolean consume(int count) {
        return this.consume(Items.BOOK, count);
    }

    public boolean consume(net.minecraft.world.item.Item item, int count) {
        int available = this.count(item);
        if (count < 0 || count > available) {
            return false;
        }
        if (count == 0) {
            return true;
        }

        int remaining = count;
        for (int slot = 0; slot < SLOT_COUNT && remaining > 0; slot++) {
            ItemStack stack = this.items.get(slot);
            if (!stack.is(item)) continue;
            int taken = Math.min(stack.getCount(), remaining);
            stack.shrink(taken);
            remaining -= taken;
            if (stack.isEmpty()) {
                this.items.set(slot, ItemStack.EMPTY);
            }
        }
        this.setChanged();
        return true;
    }

    /** Takes every slot back out. Empty-hand use remains the retrieval gesture until the altar menu owns it. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = ContainerHelper.takeItem(this.items, slot);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        if (!taken.isEmpty()) this.setChanged();
        return taken;
    }

    @Override
    public void setChanged() {
        super.setChanged();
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
        ContainerHelper.saveAllItems(output, this.items, false);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.clearSlots();
        ContainerHelper.loadAllItems(input, this.items);
        this.setItems(this.items);

        ItemStack legacyBooks = input.read(BOOKS_KEY, ItemStack.CODEC).orElse(ItemStack.EMPTY);
        // A save produced before the slot format has no Items key. If both keys are present, even an empty slot
        // list is authoritative: merging a leftover legacy copy could mint books after a partial or edited save.
        if (!input.keySet().contains(ContainerHelper.TAG_ITEMS) && legacyBooks.is(Items.BOOK)) {
            if (this.insertIntoSlots(this.items, legacyBooks) > 0) {
                // Mark the converted chunk dirty so a save writes the new slot representation before unloading.
                super.setChanged();
            }
        }
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        List<ItemStack> contents = items.stream().map(ItemStack::copy).toList();
        this.clearSlots();
        for (ItemStack stack : contents) {
            if (isBlankCarrier(stack)) {
                this.insertIntoSlots(this.items, stack);
            }
        }
    }

    @Override
    protected Component getDefaultName() {
        return DEFAULT_NAME;
    }

    @Override
    protected @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        if (this.level == null) return null;
        return new BookStorageMenu(containerId, inventory, this, this.worldPosition);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.worldPosition);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= 0 && slot < SLOT_COUNT && (stack.isEmpty() || isBlankCarrier(stack));
    }

    public static boolean isBlankCarrier(ItemStack stack) {
        return stack.is(Items.BOOK) || aetherial.rune.AeRunes.isBlank(stack);
    }

    @Override
    public void setItem(int slot, ItemStack stack, boolean insideTransaction) {
        if (!this.canPlaceItem(slot, stack)) {
            return;
        }
        super.setItem(slot, stack, insideTransaction);
    }

    @Override
    public void clearContent() {
        if (!this.isEmpty()) {
            this.clearSlots();
            this.setChanged();
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        this.setItems(this.items);
    }

    private void clearSlots() {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            this.items.set(slot, ItemStack.EMPTY);
        }
    }

    /** Fills matching stacks before empty slots, leaving the source untouched for callers to account for leftovers. */
    private int insertIntoSlots(NonNullList<ItemStack> slots, ItemStack offered) {
        int remaining = offered.getCount();
        for (ItemStack stored : slots) {
            if (!stored.isEmpty() && ItemStack.isSameItemSameComponents(stored, offered)) {
                int room = this.getMaxStackSize(stored) - stored.getCount();
                int moved = Math.min(Math.max(0, room), remaining);
                if (moved > 0) {
                    stored.grow(moved);
                    remaining -= moved;
                }
            }
        }

        for (int slot = 0; slot < slots.size() && remaining > 0; slot++) {
            if (slots.get(slot).isEmpty()) {
                int moved = Math.min(this.getMaxStackSize(offered), remaining);
                if (moved > 0) {
                    slots.set(slot, offered.copyWithCount(moved));
                    remaining -= moved;
                }
            }
        }
        return offered.getCount() - remaining;
    }
}
