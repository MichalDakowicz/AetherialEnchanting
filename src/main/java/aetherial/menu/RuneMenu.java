package aetherial.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import aetherial.extract.AePurse;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeMenus;
import aetherial.rune.AeRuneApplication;
import aetherial.rune.AeRunes;

/** Inputs stay physical until the server accepts an application; closing always returns both stacks. */
public final class RuneMenu extends AbstractContainerMenu {
    private final SimpleContainer inputs = new SimpleContainer(2);
    private final ContainerLevelAccess access;

    public RuneMenu(int id, Inventory inventory, BlockPos pos) {
        super(AeMenus.RUNE_INSCRIBER.get(), id);
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.addSlot(new Slot(this.inputs, 0, RuneLayout.ITEM_X, RuneLayout.INPUT_Y) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !AeRunes.isRune(stack) && !stack.is(Items.BOOK) && !stack.is(Items.ENCHANTED_BOOK);
            }
            @Override public int getMaxStackSize(ItemStack stack) { return 1; }
        });
        this.addSlot(new Slot(this.inputs, 1, RuneLayout.RUNE_X, RuneLayout.INPUT_Y) {
            @Override public boolean mayPlace(ItemStack stack) {
                return AeRunes.isPrepared(stack) || !AeRunes.convertLegacy(stack).isEmpty();
            }
            @Override public int getMaxStackSize(ItemStack stack) { return 1; }
        });
        this.addStandardInventorySlots(inventory, RuneLayout.INVENTORY_X, RuneLayout.INVENTORY_Y);
    }

    public RuneMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    public ItemStack target() { return this.inputs.getItem(0); }
    public ItemStack rune() { return this.inputs.getItem(1); }

    @Override public boolean stillValid(Player player) {
        return stillValid(this.access, player, AeBlocks.RUNE_INSCRIBER.get());
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (button != 0 || !this.stillValid(player) || !(player instanceof ServerPlayer serverPlayer)) return false;
        ItemStack actual = this.rune();
        ItemStack legacy = AeRunes.convertLegacy(actual);
        ItemStack rune = legacy.isEmpty() ? actual : legacy;
        AeRuneApplication.Result result = AeRuneApplication.apply(player.registryAccess(), this.target(), rune,
            AePurse.of(serverPlayer));
        if (!result.succeeded()) {
            player.sendSystemMessage(Component.translatable("message.aetherial.rune." + result.verdict().name().toLowerCase(java.util.Locale.ROOT)));
            return false;
        }
        if (!legacy.isEmpty()) actual.shrink(1);
        this.inputs.setItem(0, result.output());
        if (actual.isEmpty()) this.inputs.setItem(1, ItemStack.EMPTY);
        this.inputs.setChanged();
        this.broadcastChanges();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < 2 ? this.moveItemStackTo(stack, 2, this.slots.size(), true)
            : this.moveItemStackTo(stack, AeRunes.isPrepared(stack) || !AeRunes.convertLegacy(stack).isEmpty() ? 1 : 0,
                AeRunes.isPrepared(stack) || !AeRunes.convertLegacy(stack).isEmpty() ? 2 : 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return before;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) this.clearContainer(player, this.inputs);
    }
}
