package aetherial.block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.enchant.AeInscription;
import aetherial.menu.AltarMenu;
import aetherial.menu.AltarLayout;
import aetherial.menu.AltarViewState;
import aetherial.registry.AeBlockEntities;
import aetherial.registry.AeBlocks;
import aetherial.structure.AltarScan;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;
import aetherial.structure.SurveyCache;

/**
 * What the altar knows about the room around it.
 *
 * <p>This is the thing section 2 said was missing. {@link AltarScan} has been able to survey a room since it
 * was written and has had no caller, because the spec requires the aggregate to be <b>cached</b> and there was
 * nowhere to keep a cache — a block entity is that somewhere, and it is the reason this class exists at all
 * rather than the scan simply being called from wherever it is wanted.
 *
 * <p><b>It does not tick, and that is the rule this class is here to enforce.</b> {@code AltarScan}'s javadoc
 * has warned since it was written that a caller running it from a tick handler is the one way the structure
 * goes wrong quietly — thousands of block reads with a line walk behind each, twenty times a second, for a
 * number nobody asked for. Registering a ticker here would be exactly that mistake with a nicer shape. The
 * survey is computed when something asks and not otherwise, which is what {@link SurveyCache} is for.
 *
 * <p>The room survey is never saved because it is derived from nearby blocks. The one worked item is saved:
 * it remains in the altar between visits. The library stays in the shelves, so breaking the altar still leaves
 * the library where it was built.
 *
 * <p><b>Server side.</b> {@link #survey} takes a {@link ServerLevel} rather than a {@code Level} so that a
 * client-side call is a compile error. The client will need the numbers for section 2's in-world tethers, but
 * it will need them <i>sent</i> to it — a client that scanned for itself would disagree with the server about
 * a room whenever a chunk on the edge of the radius had not arrived.
 */
public class AltarBlockEntity extends BlockEntity implements MenuProvider {
    private final SurveyCache<RoomSurvey> survey = new SurveyCache<>();
    private AltarViewState viewState = AltarViewState.DEFAULT;
    private final SimpleContainer item = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            AltarBlockEntity.this.setChanged();
            if (AltarBlockEntity.this.level != null && !AltarBlockEntity.this.level.isClientSide()) {
                AltarBlockEntity.this.level.sendBlockUpdated(AltarBlockEntity.this.worldPosition,
                    AltarBlockEntity.this.getBlockState(), AltarBlockEntity.this.getBlockState(),
                    Block.UPDATE_CLIENTS);
            }
        }
    };

    public AltarBlockEntity(BlockPos pos, BlockState state) {
        super(AeBlockEntities.ALTAR.get(), pos, state);
    }

    /** The one persistent worked item; the menu's server slot uses this container directly. */
    public Container itemContainer() {
        return this.item;
    }

    public ItemStack item() {
        return this.item.getItem(0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!this.item().isEmpty()) output.store("worked_item", ItemStack.CODEC, this.item());
        output.putInt("view_page", this.viewState.page().ordinal());
        if (!this.viewState.enchantmentId().isEmpty()) {
            output.store("view_enchantment", Codec.STRING, this.viewState.enchantmentId());
        }
        output.putInt("view_level", this.viewState.level());
        output.putInt("view_source", this.viewState.source().ordinal());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.item.setItem(0, input.read("worked_item", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        AltarLayout.Page[] pages = AltarLayout.Page.values();
        AeInscription.Source[] sources = AeInscription.Source.values();
        int page = input.getIntOr("view_page", 0);
        int source = input.getIntOr("view_source", 0);
        this.viewState = new AltarViewState(
            pages[Math.clamp(page, 0, pages.length - 1)],
            input.read("view_enchantment", Codec.STRING).orElse(""),
            input.getIntOr("view_level", 1),
            sources[Math.clamp(source, 0, sources.length - 1)]);
    }

    public AltarViewState viewState() {
        return this.viewState;
    }

    public void setViewPage(AltarLayout.Page page) {
        this.viewState = new AltarViewState(page, this.viewState.enchantmentId(),
            this.viewState.level(), this.viewState.source());
        this.setChanged();
    }

    public void setInscriptionView(String enchantmentId, int level, AeInscription.Source source) {
        this.viewState = new AltarViewState(this.viewState.page(), enchantmentId, level, source);
        this.setChanged();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    /**
     * The room around this altar, scanned if the cached answer has gone off.
     *
     * <p>The cost is paid by whoever asks, and the cache is what keeps that from mattering — see
     * {@link SurveyCache} for why staleness is bounded by time rather than only by an invalidation signal.
     */
    public RoomSurvey survey(ServerLevel level) {
        return this.survey.get(level.getGameTime(), () -> AltarScan.survey(level, this.getBlockPos()));
    }

    /**
     * Drops the cached survey, so the next ask rescans.
     *
     * <p>For a caller that knows the room changed and wants the altar to notice now rather than within
     * {@link SurveyCache#MAX_AGE_TICKS}. Nothing in the mod calls it yet: the surfaces that will care about the
     * difference — the GUI panel and the in-world tethers — are unbuilt, and wiring it to the block events that
     * do exist would have been a mechanism with no observer. See the spec's section 2 for why those events
     * cannot be the whole answer in any case.
     */
    public void invalidateSurvey() {
        this.survey.invalidate();
    }

    /**
     * Every shelf this altar can reach, in the scan's own stable order.
     *
     * <p><b>Not cached.</b> The survey beside it is cached because it is a pile of arithmetic over thousands of
     * block reads; this is a list of positions whose block entities are the authority, and a stale position is
     * a shelf that has since been mined — which would mean filing a book into a block that is not there.
     * Positions are cheap to find again and expensive to be wrong about.
     */
    public List<ShelfBlockEntity> shelves(ServerLevel level) {
        List<ShelfBlockEntity> shelves = new ArrayList<>();
        for (BlockPos pos : AltarScan.componentsOf(level, this.getBlockPos(), ComponentRole.SHELF)) {
            if (level.getBlockEntity(pos) instanceof ShelfBlockEntity shelf) {
                shelves.add(shelf);
            }
        }
        return shelves;
    }

    /** Ordinary-book stores in reach, in stable scan order. */
    public List<BookStorageBlockEntity> bookStorages(ServerLevel level) {
        List<BookStorageBlockEntity> stores = new ArrayList<>();
        for (BlockPos pos : AltarScan.blocksOf(level, this.getBlockPos(), AeBlocks.BOOK_STORAGE.get())) {
            if (level.getBlockEntity(pos) instanceof BookStorageBlockEntity storage) {
                stores.add(storage);
            }
        }
        return stores;
    }

    /** Ritual-reagent stores in reach, in stable scan order. */
    public List<RitualStorageBlockEntity> ritualStorages(ServerLevel level) {
        List<RitualStorageBlockEntity> stores = new ArrayList<>();
        for (BlockPos pos : AltarScan.blocksOf(level, this.getBlockPos(), AeBlocks.RITUAL_STORAGE.get())) {
            if (level.getBlockEntity(pos) instanceof RitualStorageBlockEntity storage) stores.add(storage);
        }
        return stores;
    }

    /** Number of ordinary books available to become enchanted transport books. */
    public int blankBooks(ServerLevel level) {
        return this.bookStorages(level).stream().mapToInt(BookStorageBlockEntity::count).sum();
    }

    /** Deposits as many ordinary books as nearby book storage can accept. */
    public int insertBlankBooks(ServerLevel level, ItemStack offered) {
        int remaining = offered.getCount();
        for (BookStorageBlockEntity storage : this.bookStorages(level)) {
            remaining -= storage.insert(offered.copyWithCount(remaining));
            if (remaining == 0) break;
        }
        return offered.getCount() - remaining;
    }

    /** Deposits as many supported recipe items as nearby ritual storage can accept. */
    public int insertRitualItems(ServerLevel level, ItemStack offered) {
        int remaining = offered.getCount();
        for (RitualStorageBlockEntity storage : this.ritualStorages(level)) {
            remaining -= storage.insert(offered.copyWithCount(remaining));
            if (remaining == 0) break;
        }
        return offered.getCount() - remaining;
    }

    /** Unreserved ritual reagents in every nearby ritual-storage block. */
    public AeInscription.Offerings ritualStock(ServerLevel level) {
        int[] counts = new int[4];
        for (RitualStorageBlockEntity storage : this.ritualStorages(level)) {
            for (int slot = 0; slot < counts.length; slot++) counts[slot] += storage.available(slot);
        }
        return new AeInscription.Offerings(counts[0], counts[1], counts[2], counts[3]);
    }

    /** Consumes exactly {@code count} ordinary books, or changes nothing when too few are available. */
    public boolean consumeBlankBooks(ServerLevel level, int count) {
        if (count < 0 || this.blankBooks(level) < count) {
            return false;
        }
        int remaining = count;
        for (BookStorageBlockEntity storage : this.bookStorages(level)) {
            int taken = Math.min(remaining, storage.count());
            if (!storage.consume(taken)) {
                throw new IllegalStateException("book storage changed during one server operation");
            }
            remaining -= taken;
            if (remaining == 0) {
                return true;
            }
        }
        throw new IllegalStateException("counted blank books could not be consumed");
    }

    /**
     * Everything the room's shelves hold, as one library.
     *
     * <p>Section 4's library is <b>one searchable thing</b>, and this is where that is made true: the books
     * live in the shelves, and the altar is the surface they are searched and filed from. A player never sees
     * the distribution, which is the point — six shelves with six screens would be the wall of chests that
     * section exists to avoid.
     *
     * <p>Derived on every ask rather than held, because the shelves are the authority and a copy here would be
     * a second answer that can disagree with them. That is the same rule the survey follows for the same
     * reason; the difference is only that a survey is expensive enough to be worth a cache and this is not.
     */
    public Library library(ServerLevel level) {
        Map<LibraryEntry, Integer> combined = new LinkedHashMap<>();
        for (ShelfBlockEntity shelf : this.shelves(level)) {
            shelf.library().tallies().forEach((entry, count) -> combined.merge(entry, count, Integer::sum));
        }
        return Library.of(combined);
    }

    /**
     * How many books this altar's room can hold.
     *
     * <p>Storage is <b>counted, not weighed</b> — section 14's one exception to the dimming rule, and
     * {@code RoomSurvey.capacity} is what enforces it, so obstruction cannot enter here even by accident. The
     * number per shelf is {@link Library#BOOKS_PER_SHELF}, still-open 13.
     *
     * <p>Taken from the survey rather than by adding the shelves up, and the two agree by construction because
     * each shelf enforces the same per-shelf limit. Going through the survey keeps the panel — which has only
     * the survey — from needing a second source for the same figure.
     */
    public int libraryCapacity(ServerLevel level) {
        return this.survey(level).capacity(ComponentRole.SHELF, Library.BOOKS_PER_SHELF);
    }

    /**
     * Files one book into the first shelf in the room with room for it.
     *
     * <p><b>First with room, in the scan's order, rather than spread evenly.</b> A player's books then fill the
     * same shelves in the same order every time, so breaking a shelf has a predictable cost instead of taking a
     * random scattering of everything they own. Spreading evenly would mean one broken shelf damages every kind
     * at once.
     *
     * @return whether it went in. False means the room is full and <b>nothing was stored</b>, so the caller
     *         still owns the book.
     */
    public boolean file(ServerLevel level, LibraryEntry entry) {
        for (ShelfBlockEntity shelf : this.shelves(level)) {
            if (shelf.file(entry)) {
                return true;
            }
        }
        return false;
    }

    /** Files every entry atomically; on failure, entries already filed by this call are removed again. */
    public boolean fileAll(ServerLevel level, List<LibraryEntry> entries) {
        List<LibraryEntry> filed = new ArrayList<>(entries.size());
        for (LibraryEntry entry : entries) {
            if (!this.file(level, entry)) {
                filed.forEach(done -> this.take(level, done));
                return false;
            }
            filed.add(entry);
        }
        return true;
    }

    /**
     * Takes one book of this kind out of whichever shelf has one.
     *
     * @return whether it came out. False means <b>nothing was removed</b>, so a caller that mints a book on the
     *         strength of this cannot mint one the room never held.
     */
    public boolean take(ServerLevel level, LibraryEntry entry) {
        for (ShelfBlockEntity shelf : this.shelves(level)) {
            if (shelf.take(entry)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.aetherial.aetherial_altar");
    }


    /**
     * Builds the menu for a player opening the altar.
     *
     * <p>Reached only on the server — {@code AltarBlock} refuses the client side before it gets here — so the
     * cast is safe, and taking the survey at this moment is what makes the panel a snapshot of the room as it
     * was when the screen opened. {@code AltarMenu}'s javadoc says why that is the trade taken for now.
     */
    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return null;
        }
        Library library = this.library(serverLevel);
        return new AltarMenu(containerId, inventory,
            ContainerLevelAccess.create(serverLevel, this.getBlockPos()), this.surveyForOpening(serverLevel),
            library.size(), this.blankBooks(serverLevel), this.ritualStock(serverLevel), this.viewState,
            AeInscription.offerings(serverLevel, this), library);
    }

    /**
     * Sends the server menu's own survey to the client, so the two cannot disagree.
     *
     * <p><b>This is why the block does not write the survey itself.</b> {@code ServerPlayer.openMenu} calls
     * {@code createMenu} <i>first</i> and the extra-data writer second, so a block that scanned the room for
     * the buffer would be taking a second, later reading — one more full scan per open, and two answers where
     * there should be one. Whether they differed would depend on the ordering of two callbacks, which is the
     * worst kind of bug to own.
     *
     * <p>NeoForge's {@code writeClientSideData} is handed the menu that was just built, so there is exactly one
     * survey per open and the client is sent the same object the server is holding.
     */
    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.getBlockPos());
        AltarMenu.writeSurvey(buffer, menu instanceof AltarMenu altar ? altar.room() : RoomSurvey.empty());

        // The library's used count, for the same reason the survey travels: the client has to be able to reach
        // the server's own verdict, and it cannot walk a room's shelves. Taken off the menu rather than read
        // again here, so that the two sides are quoting one number -- the mistake this method's javadoc above
        // describes for the survey applies word for word to this.
        buffer.writeVarInt(menu instanceof AltarMenu altar ? altar.librarySize() : 0);
        buffer.writeVarInt(menu instanceof AltarMenu altar ? altar.blankBooks() : 0);
        AltarMenu.writeInscriptionSnapshot(buffer, menu instanceof AltarMenu altar ? altar : null);
    }

    /**
     * The snapshot the extra-data buffer carries to the client — <b>always freshly scanned</b>.
     *
     * <p>Opening the altar is a player asking "what is my room", and a question a person asked is never
     * answered from a cache. The sequence that forces this is the ordinary one: open the panel, notice a
     * Brazier is missing, place it, open the panel again. Both opens land inside one
     * {@link SurveyCache#MAX_AGE_TICKS} window, so without the invalidation the second would show the room
     * before the Brazier — and a panel that disagrees with the block the player is standing next to is worse
     * than no panel.
     *
     * <p>The cache is not undermined by this. It exists for <i>repeated</i> asks within one interaction — a
     * ritual checking its gates, a renderer drawing tethers every frame — not for the one ask a click makes.
     */
    private RoomSurvey surveyForOpening(ServerLevel level) {
        this.invalidateSurvey();
        return this.survey(level);
    }
}
