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

import aetherial.block.RitualStorageBlockEntity;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeMenus;

/** The sixteen physical reagent slots, guarded against removing stock promised to in-flight rites. */
public final class RitualStorageMenu extends AbstractContainerMenu implements StorageMenu {
    public static final int STORAGE_SLOTS = RitualStorageBlockEntity.PHYSICAL_SLOT_COUNT;
    private final Container storage;
    private final ContainerLevelAccess access;
    private final BlockPos position;

    public RitualStorageMenu(int containerId, Inventory inventory, Container storage, BlockPos position) {
        super(AeMenus.RITUAL_STORAGE.get(), containerId);
        this.storage = storage;
        this.position = position.immutable();
        this.access = ContainerLevelAccess.create(inventory.player.level(), position);

        for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            int physicalSlot = slot;
            int category = slot / RitualStorageBlockEntity.SLOTS_PER_CATEGORY;
            int stackIndex = slot % RitualStorageBlockEntity.SLOTS_PER_CATEGORY;
            this.addSlot(new Slot(storage, physicalSlot, 8 + stackIndex * 18, 18 + category * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return RitualStorageMenu.this.mayPlace(physicalSlot, stack);
                }

                @Override
                public boolean mayPickup(Player player) {
                    // A partially reserved stack is still one live ItemStack. ContainerMenu quick-move shrinks
                    // that object before setItem can enforce the flight count, so locking the whole physical slot
                    // is safer than trying to split away only the unreserved portion here.
                    return super.mayPickup(player) && RitualStorageMenu.this.reservedAmount(physicalSlot) == 0;
                }
            });
        }
        this.addStandardInventorySlots(inventory, 8, 126);
    }

    /** Client side: the block position is written by the block entity when the provider opens this menu. */
    public RitualStorageMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, inventory, clientStorage(inventory, buffer.readBlockPos()));
    }

    private RitualStorageMenu(int containerId, Inventory inventory, ClientStorage clientStorage) {
        this(containerId, inventory, clientStorage.container(), clientStorage.position());
    }

    private static ClientStorage clientStorage(Inventory inventory, BlockPos position) {
        Container storage = inventory.player.level().getBlockEntity(position) instanceof RitualStorageBlockEntity reagents
            ? reagents : new SimpleContainer(STORAGE_SLOTS);
        return new ClientStorage(storage, position);
    }

    private boolean mayPlace(int physicalSlot, ItemStack stack) {
        if (stack.isEmpty()) return true;
        int category = physicalSlot / RitualStorageBlockEntity.SLOTS_PER_CATEGORY;
        if (!stack.is(RitualStorageBlockEntity.itemAt(category))) return false;

        int firstSlot = category * RitualStorageBlockEntity.SLOTS_PER_CATEGORY;
        for (int slot = firstSlot; slot < firstSlot + RitualStorageBlockEntity.SLOTS_PER_CATEGORY; slot++) {
            ItemStack existing = this.storage.getItem(slot);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) return false;
        }
        return this.storage.canPlaceItem(physicalSlot, stack);
    }

    @Override
    public int storageSlotCount() {
        return STORAGE_SLOTS;
    }

    @Override
    public int reservedAmount(int physicalSlot) {
        if (!(this.storage instanceof RitualStorageBlockEntity ritualStorage)) return 0;
        ItemStack stack = this.storage.getItem(physicalSlot);
        return Math.max(0, stack.getCount() - ritualStorage.availableInPhysicalSlot(physicalSlot));
    }

    @Override
    public int availableAmount(int physicalSlot) {
        if (this.storage instanceof RitualStorageBlockEntity ritualStorage) {
            return ritualStorage.availableInPhysicalSlot(physicalSlot);
        }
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
        if (slotIndex < STORAGE_SLOTS) {
            // ContainerMenu mutates this live stack before its ordinary source-slot update, which bypasses the
            // reservation-aware removeItem path. Requiring a wholly unreserved slot above keeps that mutation
            // from stealing stock the ritual already promised to a pedestal.
            if (!slot.mayPickup(player)
                    || !this.moveItemStackTo(inSlot, STORAGE_SLOTS, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (RitualStorageBlockEntity.slotOf(inSlot) < 0
                || !this.moveItemStackTo(inSlot, 0, STORAGE_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (inSlot.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, before);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, AeBlocks.RITUAL_STORAGE.get());
    }

    private record ClientStorage(Container container, BlockPos position) {}
}
