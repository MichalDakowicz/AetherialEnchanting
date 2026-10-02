package aetherial.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import aetherial.block.BookStorageBlockEntity;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeMenus;

/** The four physical book slots and the player's ordinary inventory. */
public final class BookStorageMenu extends AbstractContainerMenu implements StorageMenu {
    public static final int STORAGE_SLOTS = BookStorageBlockEntity.SLOT_COUNT;
    private final Container storage;
    private final ContainerLevelAccess access;
    private final BlockPos position;

    public BookStorageMenu(int containerId, Inventory inventory, Container storage, BlockPos position) {
        super(AeMenus.BOOK_STORAGE.get(), containerId);
        this.storage = storage;
        this.position = position.immutable();
        this.access = ContainerLevelAccess.create(inventory.player.level(), position);

        for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            int physicalSlot = slot;
            this.addSlot(new Slot(storage, physicalSlot, 61 + slot % 2 * 18, 20 + slot / 2 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.isEmpty() || BookStorageBlockEntity.isBlankCarrier(stack)
                        && BookStorageMenu.this.storage.canPlaceItem(physicalSlot, stack);
                }
            });
        }
        this.addStandardInventorySlots(inventory, 8, 84);
    }

    /** Client side: the block position is written by the block entity when the provider opens this menu. */
    public BookStorageMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, inventory, clientStorage(inventory, buffer.readBlockPos()));
    }

    private BookStorageMenu(int containerId, Inventory inventory, ClientStorage clientStorage) {
        this(containerId, inventory, clientStorage.container(), clientStorage.position());
    }

    private static ClientStorage clientStorage(Inventory inventory, BlockPos position) {
        Container storage = inventory.player.level().getBlockEntity(position) instanceof BookStorageBlockEntity books
            ? books : new SimpleContainer(STORAGE_SLOTS);
        return new ClientStorage(storage, position);
    }

    @Override
    public int storageSlotCount() {
        return STORAGE_SLOTS;
    }

    @Override
    public int reservedAmount(int physicalSlot) {
        return 0;
    }

    @Override
    public int availableAmount(int physicalSlot) {
        return this.storage.getItem(physicalSlot).getCount();
    }

    @Override
    public BlockPos storagePosition() {
        return this.position;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= this.slots.size()) return ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack inSlot = slot.getItem();
        ItemStack before = inSlot.copy();
        boolean moved = slotIndex < STORAGE_SLOTS
            ? this.moveItemStackTo(inSlot, STORAGE_SLOTS, this.slots.size(), true)
            : this.moveItemStackTo(inSlot, 0, STORAGE_SLOTS, false);
        if (!moved) return ItemStack.EMPTY;

        if (inSlot.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, before);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, AeBlocks.BOOK_STORAGE.get());
    }

    private record ClientStorage(Container container, BlockPos position) {}
}
