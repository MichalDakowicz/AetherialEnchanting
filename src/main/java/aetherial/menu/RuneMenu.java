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
import aetherial.registry.AeBlocks;
import aetherial.registry.AeMenus;
import aetherial.rune.AeRuneApplication;
import aetherial.rune.AeRunes;
import aetherial.block.RuneInscriberBlockEntity;
import aetherial.ritual.AeRitualParty;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** Idle inputs return on close; starting gives the workstation custody until the ceremony finishes. */
public final class RuneMenu extends AbstractContainerMenu {
    private final SimpleContainer inputs;
    private final ContainerLevelAccess access;
    private final BlockPos pos;
    private final @Nullable RuneInscriberBlockEntity inscriber;

    public RuneMenu(int id, Inventory inventory, BlockPos pos) {
        super(AeMenus.RUNE_INSCRIBER.get(), id);
        this.pos = pos.immutable();
        this.inscriber = !inventory.player.level().isClientSide()
            && inventory.player.level().getBlockEntity(pos) instanceof RuneInscriberBlockEntity entity ? entity : null;
        this.inputs = this.inscriber == null ? new SimpleContainer(2) : this.inscriber.inputs();
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.addSlot(new Slot(this.inputs, 0, RuneLayout.ITEM_X, RuneLayout.INPUT_Y) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !RuneMenu.this.busy() && !AeRunes.isRune(stack)
                    && !stack.is(Items.BOOK) && !stack.is(Items.ENCHANTED_BOOK);
            }
            @Override public boolean mayPickup(Player player) { return !RuneMenu.this.busy(); }
            @Override public int getMaxStackSize(ItemStack stack) { return 1; }
        });
        this.addSlot(new Slot(this.inputs, 1, RuneLayout.RUNE_X, RuneLayout.INPUT_Y) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !RuneMenu.this.busy() && AeRunes.isPrepared(stack);
            }
            @Override public boolean mayPickup(Player player) { return !RuneMenu.this.busy(); }
            @Override public int getMaxStackSize(ItemStack stack) { return 1; }
        });
        this.addStandardInventorySlots(inventory, RuneLayout.INVENTORY_X, RuneLayout.INVENTORY_Y);
    }

    public RuneMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    public ItemStack target() { return this.inputs.getItem(0); }
    public ItemStack rune() { return this.inputs.getItem(1); }
    public boolean isAt(BlockPos position) { return this.pos.equals(position); }
    private boolean busy() {
        // A removed workstation already dropped its contents. Its old menu must not hand those same
        // inputs over again, including when another Inscriber has since replaced it at the same position.
        return this.inscriber != null && (this.inscriber.busy() || this.inscriber.getLevel() == null
            || this.inscriber.getLevel().getBlockEntity(this.pos) != this.inscriber);
    }

    @Override public boolean stillValid(Player player) {
        return (this.inscriber == null || this.inscriber.getLevel() != null
            && this.inscriber.getLevel().getBlockEntity(this.pos) == this.inscriber)
            && stillValid(this.access, player, AeBlocks.RUNE_INSCRIBER.get());
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (button != 0 || !this.stillValid(player) || !(player instanceof ServerPlayer serverPlayer)) return false;
        if (this.inscriber == null || this.busy() || !(player.level() instanceof ServerLevel world)) return false;
        AeRuneApplication.Verdict verdict = this.inscriber.begin(world, AeRitualParty.forRune(serverPlayer));
        if (verdict != AeRuneApplication.Verdict.ALLOWED) {
            player.sendSystemMessage(Component.translatable("message.aetherial.rune."
                + verdict.name().toLowerCase(java.util.Locale.ROOT)));
            return false;
        }
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (this.busy() || index < 0 || index >= this.slots.size()) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < 2 ? this.moveItemStackTo(stack, 2, this.slots.size(), true)
            : this.moveItemStackTo(stack, AeRunes.isPrepared(stack) ? 1 : 0,
                AeRunes.isPrepared(stack) ? 2 : 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return before;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide() && !this.busy()) this.clearContainer(player, this.inputs);
    }
}
