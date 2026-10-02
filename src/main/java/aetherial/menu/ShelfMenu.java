package aetherial.menu;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BlockEntity;

import aetherial.block.AltarBlockEntity;
import aetherial.block.ShelfBlockEntity;
import aetherial.enchant.AeItemEnchantments;
import aetherial.library.Library;
import aetherial.registry.AeMenus;

/** The local inventory of one shelf; the altar remains the aggregate search and filing surface. */
public final class ShelfMenu extends AbstractContainerMenu {
    public static final int BOOK_SLOT_COUNT = Library.BOOKS_PER_SHELF;
    public static final int PLAYER_INVENTORY_START = BOOK_SLOT_COUNT;
    public static final int SLOT_SIZE = 18;

    private final Container shelf;
    private final ContainerLevelAccess access;
    private final BlockPos shelfPosition;
    private final BlockPos altarPosition;

    /** Server-side: the block entity already verified its altar connection while building this menu. */
    public ShelfMenu(int containerId, Inventory inventory, ShelfBlockEntity shelf, BlockPos altarPosition,
                     ContainerLevelAccess access) {
        this(containerId, inventory, shelf.inventory(), access, shelf.getBlockPos(), altarPosition);
    }

    /** Client-side: the buffer names both world positions; the server still owns every decision. */
    public ShelfMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, inventory,
            new ClientPositions(buffer.readBlockPos(), buffer.readBlockPos()));
    }

    private ShelfMenu(int containerId, Inventory inventory, ClientPositions positions) {
        this(containerId, inventory, containerAt(inventory, positions.shelf()),
            ContainerLevelAccess.create(inventory.player.level(), positions.shelf()),
            positions.shelf(), positions.altar());
    }

    private ShelfMenu(int containerId, Inventory inventory, Container shelf, ContainerLevelAccess access,
                      BlockPos shelfPosition, BlockPos altarPosition) {
        super(AeMenus.SHELF.get(), containerId);
        this.shelf = shelf;
        this.access = access;
        this.shelfPosition = shelfPosition;
        this.altarPosition = altarPosition;

        for (int slot = 0; slot < BOOK_SLOT_COUNT; slot++) {
            int column = slot % 8;
            int row = slot / 8;
            this.addSlot(new Slot(this.shelf, slot, 16 + column * SLOT_SIZE, 20 + row * SLOT_SIZE) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ShelfBlockEntity.isPhysicalBook(stack) && super.mayPlace(stack);
                }

                @Override
                public int getMaxStackSize(ItemStack stack) {
                    return 1;
                }
            });
        }
        // Vanilla's own spacing keeps the inventory and hotbar aligned with every other container screen.
        this.addStandardInventorySlots(inventory, 7, 108);
    }

    public BlockPos altarPosition() {
        return this.altarPosition;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.access.evaluate((level, pos) -> {
            BlockEntity entity = level.getBlockEntity(pos);
            if (!(entity instanceof ShelfBlockEntity currentShelf)
                    || entity != this.shelf
                    || !currentShelf.stillValid(player)) {
                return false;
            }
            if (level.isClientSide()) {
                return true;
            }
            return level instanceof ServerLevel serverLevel
                && serverLevel.getBlockEntity(this.altarPosition) instanceof AltarBlockEntity altar
                && altar.connectsShelf(serverLevel, this.shelfPosition);
        }, false);
    }

    /** Shift-clicks books into this one shelf and moves stored books back to the player's inventory. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack inSlot = slot.getItem();
        ItemStack before = inSlot.copy();
        if (slotIndex < BOOK_SLOT_COUNT) {
            if (!this.moveItemStackTo(inSlot, PLAYER_INVENTORY_START, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (inSlot.is(net.minecraft.world.item.Items.ENCHANTED_BOOK) || aetherial.rune.AeRunes.isPrepared(inSlot)) {
            if (ShelfBlockEntity.isPhysicalBook(inSlot)) {
                if (!this.moveItemStackTo(inSlot, 0, BOOK_SLOT_COUNT, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (player.level().isClientSide() || !this.splitIntoThisShelf(player, slot)) {
                // Empty is important: vanilla repeats QUICK_MOVE while a successful copy is returned. A refusal
                // with the source unchanged must stop that loop instead of retrying the same item indefinitely.
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (inSlot.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    private boolean splitIntoThisShelf(Player player, Slot source) {
        if (!(player.level() instanceof ServerLevel level)
                || !(level.getBlockEntity(this.shelfPosition) instanceof ShelfBlockEntity shelf)
                || !(level.getBlockEntity(this.altarPosition) instanceof AltarBlockEntity altar)
                || !altar.connectsShelf(level, this.shelfPosition)) {
            return false;
        }

        ItemStack original = source.getItem();
        if (aetherial.rune.AeRuneBooks.hasRunePower(original)) return false;
        ItemEnchantments enchantments = original.getOrDefault(DataComponents.STORED_ENCHANTMENTS,
            ItemEnchantments.EMPTY);
        if (original.has(aetherial.registry.AeDataComponents.PHANTOM_GLIDER_WEAR)) return false;
        if (enchantments.size() < 2) {
            return false;
        }

        int inputCount = original.getCount();
        long outputCount = (long) enchantments.size() * inputCount;
        if (outputCount > shelf.room()) {
            player.sendSystemMessage(Component.translatable("message.aetherial.shelf.full"));
            return false;
        }
        int blankBookCost = inputCount * (enchantments.size() - 1);
        if (altar.blankBooks(level) < blankBookCost) {
            player.sendSystemMessage(Component.translatable("message.aetherial.shelf.requires_blanks", blankBookCost));
            return false;
        }

        List<ItemStack> split = new ArrayList<>((int) outputCount);
        for (int copy = 0; copy < inputCount; copy++) {
            for (Holder<Enchantment> enchantment : enchantments.keySet()) {
                ItemStack single = original.copyWithCount(1);
                ItemEnchantments.Mutable only = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                only.set(enchantment, enchantments.getLevel(enchantment));
                AeItemEnchantments.replace(single, only.toImmutable());
                split.add(single);
            }
        }

        if (!altar.fileAllToShelf(level, shelf, split, blankBookCost)) {
            return false;
        }
        original.shrink(inputCount);
        if (original.isEmpty()) {
            source.setByPlayer(ItemStack.EMPTY);
        } else {
            source.setChanged();
        }
        return true;
    }

    private static Container containerAt(Inventory inventory, BlockPos position) {
        BlockEntity entity = inventory.player.level().getBlockEntity(position);
        return entity instanceof ShelfBlockEntity shelf ? shelf.inventory() : new SimpleContainer(BOOK_SLOT_COUNT);
    }

    private record ClientPositions(BlockPos shelf, BlockPos altar) {}
}
