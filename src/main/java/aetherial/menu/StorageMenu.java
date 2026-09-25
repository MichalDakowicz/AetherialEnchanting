package aetherial.menu;

import net.minecraft.core.BlockPos;

/** The read-only details shared by the book and reagent storage screens. */
public interface StorageMenu {
    int storageSlotCount();

    int reservedAmount(int physicalSlot);

    int availableAmount(int physicalSlot);

    BlockPos storagePosition();
}
