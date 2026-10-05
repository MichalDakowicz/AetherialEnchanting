package aetherial.block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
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
import aetherial.registry.AeBlockTags;
import aetherial.registry.AeBlocks;
import aetherial.ritual.ActiveRitual;
import aetherial.ritual.AltarRite;
import aetherial.ritual.RiteOutcome;
import aetherial.ritual.RitualInterruption;
import aetherial.ritual.RitualKind;
import aetherial.ritual.RitualParty;
import aetherial.ritual.RitualScene;
import aetherial.ritual.RitualMotif;
import aetherial.ritual.RitualChoreography;
import aetherial.ritual.RitualPresentation;
import aetherial.ritual.RitualTiming;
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
 * <p><b>It ticks only for a ritual or its short return animation; an idle tick returns on its first line.</b>
 * This class used to
 * refuse a ticker outright, because {@code AltarScan}'s javadoc has warned since it was written that a caller
 * running it from a tick handler is the one way the structure goes wrong quietly — thousands of block reads with
 * a line walk behind each, twenty times a second, for a number nobody asked for. Section 3's staging needs a
 * ritual to advance over ticks, so there is a ticker now, and the rule it keeps is the one that mattered: the
 * survey is still computed when something asks and not otherwise ({@link SurveyCache}). A running ritual asks
 * once per checkpoint ({@link RitualKind#CHECK_INTERVAL}), which is what "a required component was removed"
 * costs; an idle altar asks nothing.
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

    /** The ritual under way, server side. Never saved — {@link ActiveRitual} says why. */
    private @Nullable ActiveRitual ritual;

    /**
     * What a client is told of the ritual under way: enough to draw it, nothing to decide with.
     *
     * <p>Server side it mirrors {@link #ritual}; client side it is all there is, arriving on the block update.
     */
    public record Showing(RitualKind kind, long startedAt, RitualScene scene, List<RitualMotif> motifs,
                          List<BlockPos> sources, double initialLift, RitualTiming timing) {
        public Showing {
            motifs = motifs.stream().limit(12).toList();
            sources = sources.stream().limit(12).map(BlockPos::immutable).toList();
        }

        public RitualMotif motif() { return this.motifs.stream().findFirst().orElse(RitualMotif.NONE); }
    }

    public record Ending(Showing showing, long resolvedAt, RitualChoreography.Resolution resolution) {}

    private @Nullable Showing showing;
    private @Nullable Ending ending;
    // Carry the integrated turn through conclusion/cleanup. A reset to the world's idle clock visibly snaps yaw.
    private double rotationOffset;
    private final SimpleContainer item = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            AltarBlockEntity.this.setChanged();
            if (AltarBlockEntity.this.level != null && !AltarBlockEntity.this.level.isClientSide()) {
                if (AltarBlockEntity.this.ritual == null) {
                    // Menu access resumes at the result. A taken/replaced item must not inherit the old infusion.
                    AltarBlockEntity.this.clearEnding(AltarBlockEntity.this.level.getGameTime());
                }
                AltarBlockEntity.this.level.sendBlockUpdated(AltarBlockEntity.this.worldPosition,
                    AltarBlockEntity.this.getBlockState(), AltarBlockEntity.this.getBlockState(),
                    Block.UPDATE_CLIENTS);
            }
        }
    };

    /**
     * The enchanting page's lapis well. <b>Kept in the altar, like the worked item</b>, rather than in the screen
     * and handed back on close as vanilla's table does — because the fourth offer is a rite that runs after the
     * screen has closed, and draws its lapis as it goes. Drops when the altar is broken.
     */
    private final SimpleContainer lapis = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            AltarBlockEntity.this.setChanged();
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

    /** The lapis well; the menu's server slot uses this container directly. */
    public Container lapisContainer() {
        return this.lapis;
    }

    /** Lapis the enchanting page can spend: the well, then the room's ritual storage. */
    public int lapisAvailable(ServerLevel level) {
        return this.lapis.getItem(0).getCount() + this.ritualStock(level).lapis();
    }

    /**
     * Spends lapis from the well first and ritual storage for the rest, or spends nothing.
     *
     * <p>The user's answer was that the page takes from storage <i>when the well is empty</i>; a well holding less
     * than the price is read the same way for the part it cannot cover, because refusing a player who has one lapis
     * in the well and a chest-load in storage would be the page being difficult on purpose.
     */
    public boolean spendLapis(ServerLevel level, int count) {
        ItemStack well = this.lapis.getItem(0);
        int fromWell = Math.min(count, well.getCount());
        int fromStorage = count - fromWell;
        if (fromStorage > 0 && !this.consumeRitualItems(level, 0, fromStorage)) {
            return false;
        }
        if (fromWell > 0) {
            well.shrink(fromWell);
            this.lapis.setChanged();
        }
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!this.item().isEmpty()) output.store("worked_item", ItemStack.CODEC, this.item());
        if (!this.lapis.getItem(0).isEmpty()) output.store("lapis_well", ItemStack.CODEC, this.lapis.getItem(0));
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
        this.lapis.setItem(0, input.read("lapis_well", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        AltarLayout.Page[] pages = AltarLayout.Page.values();
        AeInscription.Source[] sources = AeInscription.Source.values();
        int page = input.getIntOr("view_page", 0);
        int source = input.getIntOr("view_source", 0);
        this.viewState = new AltarViewState(
            pages[Math.clamp(page, 0, pages.length - 1)],
            input.read("view_enchantment", Codec.STRING).orElse(""),
            input.getIntOr("view_level", 1),
            sources[Math.clamp(source, 0, sources.length - 1)]);

        // Only a client's block update carries these -- see getUpdateTag. A server loading from disk finds none,
        // which is right: no ritual can have begun before the block entity was loaded.
        if (this.ritual == null) {
            Showing snapshot = input.getString("ritual_kind")
                .flatMap(AltarBlockEntity::kindNamed)
                .map(kind -> new Showing(kind, input.getLongOr("ritual_started", 0L),
                    enumNamed(RitualScene.class, input.getStringOr("ritual_scene", ""), RitualScene.forKind(kind)),
                    input.read("ritual_motifs", Codec.STRING.listOf())
                        .map(names -> names.stream().limit(12)
                            .map(name -> enumNamed(RitualMotif.class, name, RitualMotif.NONE)).toList())
                        .orElseGet(() -> List.of(enumNamed(RitualMotif.class,
                            input.getStringOr("ritual_motif", ""), RitualMotif.NONE))),
                    input.read("ritual_sources", BlockPos.CODEC.listOf()).orElse(List.of()),
                    input.read("ritual_lift_from", Codec.DOUBLE).orElse(0.0),
                    enumNamed(RitualTiming.class, input.getStringOr("ritual_timing", ""), RitualTiming.forKind(kind))))
                .orElse(null);
            this.rotationOffset = input.read("ritual_rotation", Codec.DOUBLE).orElse(0.0);
            this.ending = snapshot == null ? null : input.getString("ritual_resolution")
                .map(name -> new Ending(snapshot, input.getLongOr("ritual_resolved", 0L),
                    enumNamed(RitualChoreography.Resolution.class, name, RitualChoreography.Resolution.INTERRUPTED)))
                .orElse(null);
            this.showing = this.ending == null ? snapshot : null;
        }
    }

    private static Optional<RitualKind> kindNamed(String name) {
        for (RitualKind kind : RitualKind.values()) {
            if (kind.name().equals(name)) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }

    private static <E extends Enum<E>> E enumNamed(Class<E> type, String name, E fallback) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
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

    /**
     * The saved state, and the ritual under way.
     *
     * <p><b>The ritual rides the update tag and never the save</b>, so a client can draw it while a restarted
     * server finds no ritual it would have to resume. {@link #loadAdditional} reads it back only where it is
     * present, which is only ever on a client.
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = this.saveCustomOnly(registries);
        Showing snapshot = this.showing != null ? this.showing : this.ending == null ? null : this.ending.showing();
        tag.putDouble("ritual_rotation", this.rotationOffset);
        if (snapshot != null) {
            tag.putString("ritual_kind", snapshot.kind().name());
            tag.putLong("ritual_started", snapshot.startedAt());
            tag.putString("ritual_scene", snapshot.scene().name());
            tag.putString("ritual_motif", snapshot.motif().name());
            Codec.STRING.listOf().encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,
                snapshot.motifs().stream().map(Enum::name).toList()).result()
                .ifPresent(motifs -> tag.put("ritual_motifs", motifs));
            tag.putDouble("ritual_lift_from", snapshot.initialLift());
            tag.putString("ritual_timing", snapshot.timing().name());
            BlockPos.CODEC.listOf().encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, snapshot.sources())
                .result().ifPresent(sources -> tag.put("ritual_sources", sources));
        }
        if (this.ending != null) {
            tag.putLong("ritual_resolved", this.ending.resolvedAt());
            tag.putString("ritual_resolution", this.ending.resolution().name());
        }
        return tag;
    }

    /** Whether a ritual is under way. Correct on both sides — the client learns it from the block update. */
    public boolean ritualRunning() {
        return this.showing != null;
    }

    /** The ritual a renderer should draw, or null. */
    public @Nullable Showing showing() {
        return this.showing;
    }

    public @Nullable Ending ending() {
        return this.ending;
    }

    /** Uses a server clock on both sides, so late viewers seek the finale instead of replaying its opening. */
    public RitualPresentation.Pose presentation(double now) {
        if (this.showing != null) {
            return RitualPresentation.work(now, now - this.showing.startedAt(), this.showing.timing().workTicks(),
                this.showing.initialLift(), this.rotationOffset);
        }
        if (this.ending != null) {
            Showing work = this.ending.showing();
            return RitualPresentation.ending(now, now - this.ending.resolvedAt(),
                this.ending.resolvedAt() - work.startedAt(), work.timing().workTicks(), work.initialLift(),
                this.ending.resolution() == RitualChoreography.Resolution.SUCCESS, this.rotationOffset, work.timing());
        }
        return RitualPresentation.idle(now, this.rotationOffset);
    }

    /** The ritual under way, server side, for a test to inspect. */
    public @Nullable ActiveRitual ritual() {
        return this.ritual;
    }

    /**
     * Section 3: the GUI has decided, and the world performs.
     *
     * <p>Refused while another ritual runs here, because one altar has one item to work on. Every screen open on
     * this altar is closed — the one that committed, and any other player's — so nobody can reach into the slot
     * while the item is being worked. The altar refuses to open again until the ritual ends.
     *
     * @return whether it began. The caller has already asked the operation's verdict.
     */
    public boolean beginRitual(ServerLevel level, AltarRite rite, RitualParty.Resolver payer) {
        if (this.ritual != null) {
            return false;
        }
        double initialLift = 0;
        if (this.ending != null) {
            Showing work = this.ending.showing();
            double elapsed = level.getGameTime() - this.ending.resolvedAt();
            double worked = this.ending.resolvedAt() - work.startedAt();
            initialLift = RitualPresentation.endingLift(elapsed, worked, work.timing().workTicks(), work.initialLift(),
                this.ending.resolution() == RitualChoreography.Resolution.SUCCESS, work.timing());
            this.rotationOffset += RitualPresentation.endingSpin(elapsed, worked, work.timing().workTicks(), work.timing());
        }
        this.ending = null;
        this.ritual = new ActiveRitual(rite, payer, this.item(), level.getGameTime());
        this.showing = new Showing(rite.kind(), level.getGameTime(), rite.scene(), rite.motifs(),
            rite.visualSources(level, this), initialLift, this.ritual.timing());
        for (ServerPlayer viewer : level.players()) {
            if (viewer.containerMenu instanceof AltarMenu menu && menu.isAt(this.getBlockPos())) {
                viewer.closeContainer();
            }
        }
        this.sync();
        this.sound(level, SoundEvents.BEACON_ACTIVATE, 0.7F, 1.6F);
        return true;
    }

    /** The server owns work and outcomes; each client draws local, short-lived particle choreography. */
    public static void tick(Level level, BlockPos pos, BlockState state, AltarBlockEntity altar) {
        if (altar.showing == null && altar.ending == null) {
            return;
        }
        if (level instanceof ServerLevel server) {
            if (altar.ritual != null) {
                altar.ritual.tick(server, altar).ifPresent(conclusion -> altar.conclude(server, conclusion));
            }
            if (altar.ending != null
                    && level.getGameTime() - altar.ending.resolvedAt() >= altar.ending.showing().timing().endingTicks()) {
                altar.clearEnding(level.getGameTime());
                altar.sync();
            }
            return;
        }
        aetherial.ritual.RitualParticles.draw(level, pos, altar);
    }

    private void clearEnding(long now) {
        if (this.ending == null) return;
        Showing work = this.ending.showing();
        this.rotationOffset += RitualPresentation.endingSpin(now - this.ending.resolvedAt(),
            this.ending.resolvedAt() - work.startedAt(), work.timing().workTicks(), work.timing());
        this.ending = null;
    }

    /**
     * The altar is being broken while it works. The worked item drops as the block does, unchanged, and nothing
     * more is taken — section 3's interruption, and the first of the two the user chose.
     */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.ritual != null && this.level instanceof ServerLevel server) {
            this.conclude(server, new ActiveRitual.Conclusion.Interrupted(RitualInterruption.ALTAR_BROKEN));
        }
        if (this.level instanceof ServerLevel server) {
            // Loot evaluation is skipped by creative break and plain replacement. Custody ends when the
            // block entity is removed, as it does for native Container block entities in 26.2.
            Containers.dropContents(server, pos, this.item);
            Containers.dropContents(server, pos, this.lapis);
        }
    }

    private void conclude(ServerLevel level, ActiveRitual.Conclusion conclusion) {
        ActiveRitual ended = this.ritual;
        Showing finished = this.showing;
        var resolution = switch (conclusion) {
            case ActiveRitual.Conclusion.Interrupted ignored -> RitualChoreography.Resolution.INTERRUPTED;
            case ActiveRitual.Conclusion.Completed(RiteOutcome outcome) -> switch (outcome.ending()) {
                case SUCCEEDED -> RitualChoreography.Resolution.SUCCESS;
                case FAILED -> RitualChoreography.Resolution.FAILURE;
                case LOCKED -> RitualChoreography.Resolution.LOCKED;
            };
        };
        if (finished != null) {
            this.rotationOffset += RitualPresentation.workSpin(level.getGameTime() - finished.startedAt(),
                finished.timing().workTicks());
            this.ending = new Ending(finished, level.getGameTime(), resolution);
        }
        this.ritual = null;
        this.showing = null;
        if (!this.isRemoved()) {
            this.sync();
        }
        Optional<RitualParty> party = ended == null ? Optional.empty() : ended.party(level);

        switch (conclusion) {
            case ActiveRitual.Conclusion.Interrupted(RitualInterruption why) -> {
                if (why == RitualInterruption.ALTAR_BROKEN) {
                    aetherial.ritual.RitualParticles.broken(level, this.worldPosition,
                        this.presentation(level.getGameTime()).height());
                }
                this.sound(level, SoundEvents.BEACON_DEACTIVATE, 0.8F, 1.2F);
                party.ifPresent(player -> player.tell(Component.translatable(why.messageKey())));
            }
            case ActiveRitual.Conclusion.Completed(RiteOutcome outcome) -> {
                this.show(level, outcome.ending());
                // Made things go to the player. With nobody to take them -- which only a test can arrange, since
                // the last instalment was charged to them this very tick -- they pop out of the altar rather
                // than vanish.
                for (ItemStack made : outcome.handOver()) {
                    if (party.isPresent()) {
                        party.get().receive(made);
                    } else {
                        Containers.dropItemStack(level, this.worldPosition.getX() + 0.5,
                            this.worldPosition.getY() + 1.2, this.worldPosition.getZ() + 0.5, made);
                    }
                }
                party.ifPresent(player -> player.tell(Component.translatable(outcome.messageKey())));
            }
        }
    }

    /** Section 3: failure is visible. It happens in the world, where the player can see what went wrong. */
    private void show(ServerLevel level, RiteOutcome.Ending ending) {
        switch (ending) {
            case SUCCEEDED -> {
                this.sound(level, SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F, 1.0F);
            }
            case FAILED -> {
                this.sound(level, SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.8F);
            }
            case LOCKED -> {
                // The harshest outcome in the mod, and section 6 requires it to be legible, so it is made to look
                // and sound worse than a failure on purpose rather than sharing its smoke.
                this.sound(level, SoundEvents.ELDER_GUARDIAN_CURSE, 0.6F, 0.7F);
            }
        }
    }

    private void sync() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(),
                Block.UPDATE_CLIENTS);
        }
    }

    private void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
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

    /** Whether a position is one of this altar's shelf components, using the scan's exact cube-and-tag rule. */
    public boolean connectsShelf(ServerLevel level, BlockPos shelf) {
        BlockPos altar = this.getBlockPos();
        return level.getBlockEntity(altar) == this
            && !altar.equals(shelf)
            && Math.abs(altar.getX() - shelf.getX()) <= AltarScan.RADIUS
            && Math.abs(altar.getY() - shelf.getY()) <= AltarScan.RADIUS
            && Math.abs(altar.getZ() - shelf.getZ()) <= AltarScan.RADIUS
            && level.getBlockState(shelf).is(AeBlockTags.of(ComponentRole.SHELF));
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

    public int blankRunes(ServerLevel level) {
        return this.bookStorages(level).stream().mapToInt(store -> store.count(aetherial.registry.AeItems.RUNE.get())).sum();
    }

    public int blankCarriers(ServerLevel level, List<aetherial.extract.AeExtraction.Candidate> chosen) {
        int runes = (int) chosen.stream().filter(row -> aetherial.enchant.AeEnchantmentProfile.isRune(row.enchantment())).count();
        return this.blankRunes(level) >= runes && this.blankBooks(level) >= chosen.size() - runes ? chosen.size() : 0;
    }

    public boolean consumeBlankCarriers(ServerLevel level, List<aetherial.extract.AeExtraction.Candidate> chosen) {
        if (this.blankCarriers(level, chosen) < chosen.size()) return false;
        int runes = (int) chosen.stream().filter(row -> aetherial.enchant.AeEnchantmentProfile.isRune(row.enchantment())).count();
        this.consumeBlankBooks(level, chosen.size() - runes);
        int remaining = runes;
        for (BookStorageBlockEntity store : this.bookStorages(level)) {
            int taken = Math.min(remaining, store.count(aetherial.registry.AeItems.RUNE.get()));
            if (!store.consume(aetherial.registry.AeItems.RUNE.get(), taken)) throw new IllegalStateException("rune storage changed during extraction");
            remaining -= taken;
            if (remaining == 0) return true;
        }
        return remaining == 0;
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

    /**
     * Consumes exactly {@code count} of one reagent from the room's ritual storage, or changes nothing when there
     * is less. All or nothing, for the reason blank books are: a price is paid or it is not.
     */
    public boolean consumeRitualItems(ServerLevel level, int slot, int count) {
        List<RitualStorageBlockEntity> stores = this.ritualStorages(level);
        if (count < 0 || stores.stream().mapToInt(store -> store.available(slot)).sum() < count) {
            return false;
        }
        int remaining = count;
        for (RitualStorageBlockEntity store : stores) {
            remaining -= store.take(slot, remaining);
            if (remaining == 0) {
                break;
            }
        }
        return true;
    }

    /** Consumes exactly {@code count} ordinary books, or changes nothing when too few are available. */
    public boolean consumeBlankBooks(ServerLevel level, int count) {
        if (count < 0 || this.blankBooks(level) < count) {
            return false;
        }
        if (count == 0) {
            return true;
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
     * live in the shelves, and the altar aggregates their projections for room-wide search and filing. A player
     * can inspect a shelf directly when it is connected, but the search does not change with that local view —
     * six shelves still read as one library rather than as six unrelated lists.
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

    /**
     * Files a transported book into the room as one-enchantment books. The input book is already split into
     * component-preserving copies, and every extra copy is paid for by one ordinary book in Book Storage.
     */
    public boolean fileAll(ServerLevel level, List<ItemStack> books) {
        return this.fileAll(level, books, false);
    }

    public boolean fileAll(ServerLevel level, List<ItemStack> books, boolean free) {
        if (books.isEmpty() || books.stream().anyMatch(book -> !ShelfBlockEntity.isPhysicalBook(book))) {
            return false;
        }

        int blanks = free ? 0 : books.size() - 1;
        List<ShelfBlockEntity> shelves = this.shelves(level);
        if (this.blankBooks(level) < blanks
                || shelves.stream().mapToInt(ShelfBlockEntity::room).sum() < books.size()) {
            return false;
        }

        List<ItemStack> filed = new ArrayList<>(books.size());
        int shelfIndex = 0;
        for (ItemStack book : books) {
            while (shelfIndex < shelves.size() && shelves.get(shelfIndex).isFull()) {
                shelfIndex++;
            }
            if (shelfIndex == shelves.size() || !shelves.get(shelfIndex).file(book)) {
                this.unfileExact(level, filed);
                return false;
            }
            filed.add(book.copyWithCount(1));
        }

        // All participating block entities are on this server thread. The earlier count check therefore makes
        // this one all-or-nothing consume stable for the duration of the operation; rollback below still covers
        // a storage entity that changed unexpectedly during a mod callback.
        if (!this.consumeBlankBooks(level, blanks)) {
            this.unfileExact(level, filed);
            return false;
        }
        return true;
    }

    /**
     * Files a direct-shelf submission into this exact shelf, paying only for enchantments split off the input.
     *
     * <p>The altar's ordinary filing path is intentionally allowed to spill over to later shelves. A player
     * standing at one shelf has made a different request: put these books here or put none of them here. The
     * same preflight and rollback rules apply, but the connected shelf is both the entire capacity check and
     * the entire write set, so a neighboring shelf cannot quietly receive overflow.
     */
    public boolean fileAllToShelf(ServerLevel level, ShelfBlockEntity shelf, List<ItemStack> books,
                                  int blankBookCost) {
        if (books.isEmpty() || blankBookCost < 0
                || books.stream().anyMatch(book -> !ShelfBlockEntity.isPhysicalBook(book))
                || level.getBlockEntity(shelf.getBlockPos()) != shelf
                || !this.shelves(level).contains(shelf)
                || shelf.room() < books.size()
                || this.blankBooks(level) < blankBookCost) {
            return false;
        }

        List<ItemStack> filed = new ArrayList<>(books.size());
        for (ItemStack book : books) {
            if (!shelf.file(book)) {
                for (ItemStack inserted : filed) {
                    shelf.takeBook(inserted);
                }
                return false;
            }
            filed.add(book.copyWithCount(1));
        }

        // The one-server-thread preflight makes this stable across the write. Rollback still protects the
        // original book if an extension changes storage as part of an insertion callback.
        if (!this.consumeBlankBooks(level, blankBookCost)) {
            for (ItemStack inserted : filed) {
                shelf.takeBook(inserted);
            }
            return false;
        }
        return true;
    }

    private void unfileExact(ServerLevel level, List<ItemStack> books) {
        for (ItemStack book : books) {
            for (ShelfBlockEntity shelf : this.shelves(level)) {
                if (shelf.takeBook(book)) {
                    break;
                }
            }
        }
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

    /** Takes out the actual stored book, preserving its non-enchantment components. */
    public ItemStack takeBook(ServerLevel level, LibraryEntry entry) {
        for (ShelfBlockEntity shelf : this.shelves(level)) {
            ItemStack book = shelf.takeBook(entry);
            if (!book.isEmpty()) {
                return book;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Creative inscription retains the actual carrier and all its components on the shelf. */
    public ItemStack copyBook(ServerLevel level, LibraryEntry entry) {
        for (ShelfBlockEntity shelf : this.shelves(level)) {
            ItemStack book = shelf.copyBook(entry);
            if (!book.isEmpty()) return book;
        }
        return ItemStack.EMPTY;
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
        buffer.writeVarInt(menu instanceof AltarMenu altar ? altar.blankRunes() : 0);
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
