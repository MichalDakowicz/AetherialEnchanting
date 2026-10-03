package aetherial.block;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import aetherial.AetherialEnchanting;
import aetherial.library.AeLibrary;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.menu.ShelfMenu;
import aetherial.registry.AeBlockEntities;
import aetherial.structure.AltarScan;

/** The sixteen physical enchanted-book slots owned by one shelf. */
public class ShelfBlockEntity extends BlockEntity implements Container, MenuProvider {
    private static final String LEGACY_LIBRARY_KEY = "library";
    private static final String SLOT_KEY_PREFIX = "book_";

    private boolean loading;
    private boolean reportedLegacyIssue;
    private Library legacyLibrary = Library.EMPTY;

    private final SimpleContainer books = new SimpleContainer(Library.BOOKS_PER_SHELF) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return ShelfBlockEntity.isPhysicalBook(stack);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (!stack.isEmpty() && !ShelfBlockEntity.isPhysicalBook(stack)) {
                return;
            }
            super.setItem(slot, stack);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!ShelfBlockEntity.this.loading) {
                ShelfBlockEntity.this.booksChanged();
            }
        }
    };

    public ShelfBlockEntity(BlockPos pos, BlockState state) {
        super(AeBlockEntities.SHELF.get(), pos, state);
    }

    /** The physical slots, for block interactions and the menu or transfer surface added later. */
    public Container inventory() {
        this.materializeLegacy();
        return this;
    }

    /** The closest altar whose scan actually includes this shelf, not merely one close enough by distance. */
    public Optional<AltarBlockEntity> connectedAltar(ServerLevel serverLevel) {
        if (serverLevel.getBlockEntity(this.worldPosition) != this) {
            return Optional.empty();
        }

        AltarBlockEntity closest = null;
        double closestDistance = Double.POSITIVE_INFINITY;
        BlockPos min = this.worldPosition.offset(-AltarScan.RADIUS, -AltarScan.RADIUS, -AltarScan.RADIUS);
        BlockPos max = this.worldPosition.offset(AltarScan.RADIUS, AltarScan.RADIUS, AltarScan.RADIUS);
        for (BlockPos candidate : BlockPos.betweenClosed(min, max)) {
            if (!(serverLevel.getBlockEntity(candidate) instanceof AltarBlockEntity altar)
                    || !altar.connectsShelf(serverLevel, this.worldPosition)) {
                continue;
            }
            double distance = this.worldPosition.distSqr(candidate);
            if (distance < closestDistance) {
                closest = altar;
                closestDistance = distance;
            }
        }
        return Optional.ofNullable(closest);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.aetherial.shelf");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return this.connectedAltar(serverLevel)
            .map(altar -> new ShelfMenu(containerId, inventory, this, altar.getBlockPos(),
                ContainerLevelAccess.create(serverLevel, this.getBlockPos())))
            .orElse(null);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.worldPosition);
        buffer.writeBlockPos(menu instanceof ShelfMenu shelfMenu ? shelfMenu.altarPosition() : BlockPos.ZERO);
    }

    @Override
    public int getContainerSize() {
        return Library.BOOKS_PER_SHELF;
    }

    @Override
    public boolean isEmpty() {
        return this.books.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        this.materializeLegacy();
        return this.books.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return this.books.removeItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return this.books.removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (stack.isEmpty() || isPhysicalBook(stack)) {
            this.books.setItem(slot, stack);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isPhysicalBook(stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player, 4.5F);
    }

    @Override
    public void clearContent() {
        for (int slot = 0; slot < this.books.getContainerSize(); slot++) {
            this.books.removeItemNoUpdate(slot);
        }
        this.books.setChanged();
    }

    /** A searchable projection of the enchantments in the actual slots. */
    public Library library() {
        this.materializeLegacy();
        Map<LibraryEntry, Integer> entries = new LinkedHashMap<>();
        for (int slot = 0; slot < this.books.getContainerSize(); slot++) {
            ItemStack book = this.books.getItem(slot);
            if (!isPhysicalBook(book)) {
                continue;
            }
            ItemEnchantments enchantments = aetherial.rune.AeRunes.enchantments(book);
            Holder<Enchantment> enchantment = enchantments.keySet().iterator().next();
            LibraryEntry entry = AeLibrary.entryOf(enchantment, enchantments.getLevel(enchantment));
            entries.merge(entry, book.getCount(), Integer::sum);
        }
        return Library.of(entries);
    }

    /** Number of books this shelf can still take. */
    public int room() {
        this.materializeLegacy();
        int used = 0;
        for (int slot = 0; slot < this.books.getContainerSize(); slot++) {
            used += this.books.getItem(slot).getCount();
        }
        return Math.max(0, Library.BOOKS_PER_SHELF - used);
    }

    public boolean isFull() {
        return this.room() == 0;
    }

    /** Stores one physical, single-enchantment book, keeping every other item component intact. */
    public boolean file(ItemStack book) {
        this.materializeLegacy();
        return this.insertPhysicalBook(book);
    }

    /** Creates the transport book for a game-free library entry and stores it in the first free slot. */
    public boolean file(LibraryEntry entry) {
        this.materializeLegacy();
        if (this.level == null) {
            return false;
        }
        Optional<Holder.Reference<Enchantment>> enchantment =
            AeLibrary.resolve(this.level.registryAccess(), entry);
        return enchantment.map(value -> this.insertPhysicalBook(
            aetherial.rune.AeRunes.carrier(value, entry.level()))).orElse(false);
    }

    /** Removes one book of this kind. */
    public boolean take(LibraryEntry entry) {
        return !this.takeBook(entry).isEmpty();
    }

    /** Removes and returns the original stack so its non-enchantment components survive withdrawal. */
    public ItemStack takeBook(LibraryEntry entry) {
        int slot = this.bookSlot(entry);
        return slot < 0 ? ItemStack.EMPTY : this.books.removeItem(slot, 1);
    }

    public ItemStack copyBook(LibraryEntry entry) {
        int slot = this.bookSlot(entry);
        return slot < 0 ? ItemStack.EMPTY : this.books.getItem(slot).copyWithCount(1);
    }

    private int bookSlot(LibraryEntry entry) {
        this.materializeLegacy();
        for (int slot = 0; slot < this.books.getContainerSize(); slot++) {
            ItemStack book = this.books.getItem(slot);
            if (!isPhysicalBook(book)) {
                continue;
            }
            ItemEnchantments enchantments = aetherial.rune.AeRunes.enchantments(book);
            Holder<Enchantment> enchantment = enchantments.keySet().iterator().next();
            if (AeLibrary.entryOf(enchantment, enchantments.getLevel(enchantment)).equals(entry)) {
                return slot;
            }
        }
        return -1;
    }

    /** Removes one exact physical copy, used to roll back an all-or-nothing room filing. */
    public boolean takeBook(ItemStack expected) {
        for (int slot = 0; slot < this.books.getContainerSize(); slot++) {
            ItemStack stored = this.books.getItem(slot);
            if (!stored.isEmpty() && ItemStack.isSameItemSameComponents(stored, expected)) {
                this.books.removeItem(slot, 1);
                return true;
            }
        }
        return false;
    }

    private boolean insertPhysicalBook(ItemStack book) {
        if (!isPhysicalBook(book)) {
            return false;
        }
        for (int slot = 0; slot < this.books.getContainerSize(); slot++) {
            if (this.books.getItem(slot).isEmpty()) {
                this.books.setItem(slot, book.copyWithCount(1));
                return true;
            }
        }
        return false;
    }

    public static boolean isPhysicalBook(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.ENCHANTED_BOOK) && !aetherial.rune.AeRunes.isRune(stack)
                || stack.getCount() != 1) return false;
        ItemEnchantments enchantments = aetherial.rune.AeRunes.enchantments(stack);
        if (enchantments.size() != 1) return false;
        Holder<Enchantment> only = enchantments.keySet().iterator().next();
        return stack.is(Items.ENCHANTED_BOOK) ? !aetherial.enchant.AeEnchantmentProfile.isRune(only)
            : aetherial.rune.AeRunes.isPrepared(stack);
    }

    private void booksChanged() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(),
                Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Old shelves stored a counted `library` list. Materialize every resolvable entry, keeping unresolved or
     * overflow rows under that same key so another mod or datapack load cannot turn them into permanent loss.
     */
    private void materializeLegacy() {
        if (this.legacyLibrary.isEmpty() || this.level == null) {
            return;
        }

        Map<LibraryEntry, Integer> remaining = new LinkedHashMap<>();
        Map<LibraryEntry, String> reasons = new LinkedHashMap<>();
        for (Map.Entry<LibraryEntry, Integer> row : this.legacyLibrary.tallies().entrySet()) {
            LibraryEntry entry = row.getKey();
            int count = row.getValue();
            Optional<Holder.Reference<Enchantment>> resolved = AeLibrary.resolve(this.level.registryAccess(), entry);
            if (resolved.isEmpty()) {
                remaining.put(entry, count);
                reasons.put(entry, "its enchantment is not registered");
                continue;
            }

            int left = count;
            while (left > 0) {
                ItemStack book = aetherial.rune.AeRunes.carrier(resolved.orElseThrow(), entry.level());
                if (!this.insertPhysicalBook(book)) {
                    break;
                }
                left--;
            }
            if (left > 0) {
                remaining.put(entry, left);
                reasons.put(entry, "the shelf has no free physical slot");
            }
        }

        Library stillLegacy = Library.of(remaining);
        if (!stillLegacy.equals(this.legacyLibrary)) {
            this.legacyLibrary = stillLegacy;
            this.setChanged();
        }
        if (stillLegacy.isEmpty()) {
            this.reportedLegacyIssue = false;
        } else if (!this.reportedLegacyIssue) {
            reasons.forEach((entry, reason) -> {
                Integer count = remaining.get(entry);
                if (count != null) {
                    AetherialEnchanting.LOGGER.warn(
                        "Preserving legacy shelf entry {} level {} x{} at {} because {}; it remains saved under '{}'",
                        entry.enchantmentId(), entry.level(), count, this.worldPosition, reason, LEGACY_LIBRARY_KEY);
                }
            });
            this.reportedLegacyIssue = true;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        this.materializeLegacy();
        super.saveAdditional(output);
        for (int slot = 0; slot < this.books.getContainerSize(); slot++) {
            ItemStack book = this.books.getItem(slot);
            if (!book.isEmpty()) {
                output.store(SLOT_KEY_PREFIX + slot, ItemStack.CODEC, book);
            }
        }
        if (!this.legacyLibrary.isEmpty()) {
            output.store(LEGACY_LIBRARY_KEY, AeLibrary.CODEC, this.legacyLibrary);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.loading = true;
        try {
            for (int slot = 0; slot < this.books.getContainerSize(); slot++) {
                ItemStack book = input.read(SLOT_KEY_PREFIX + slot, ItemStack.CODEC).orElse(ItemStack.EMPTY);
                var migrated = aetherial.rune.AeRuneBooks.migrate(book);
                if (migrated.size() == 1) book = migrated.getFirst();
                this.books.setItem(slot, book);
            }
        } finally {
            this.loading = false;
        }
        this.legacyLibrary = input.read(LEGACY_LIBRARY_KEY, AeLibrary.CODEC).orElse(Library.EMPTY);
        this.reportedLegacyIssue = false;
        this.materializeLegacy();
    }
}
