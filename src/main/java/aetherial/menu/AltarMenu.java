package aetherial.menu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ArmorSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.resources.Identifier;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;

import aetherial.block.AltarBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.block.RitualStorageBlockEntity;
import aetherial.curse.AeCurseRemoval;
import aetherial.curse.CurseFate;
import aetherial.enchant.AeEnchantingTable;
import aetherial.enchant.AeInscription;
import aetherial.enchant.EnchantingTab;
import aetherial.integrity.AeIntegrityGrant;
import aetherial.enchant.InscriptionCost;
import aetherial.enchant.AeOfferingPreparation;
import aetherial.enchant.AeSealStrip;
import aetherial.enchant.AeItemEnchantments;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.library.AeLibrary;
import aetherial.extract.AeExtraction;
import aetherial.extract.AeOverCapExtraction;
import aetherial.extract.AePurse;
import aetherial.extract.Purse;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeMenus;
import aetherial.ritual.AeRitualParty;
import aetherial.ritual.AltarRite;
import aetherial.ritual.CurseRite;
import aetherial.ritual.ExtractionRite;
import aetherial.ritual.InscriptionRite;
import aetherial.ritual.OverCapRite;
import aetherial.ritual.RepairRite;
import aetherial.repair.AeAltarRepair;
import aetherial.structure.ComponentRole;
import aetherial.structure.AltarScan;
import aetherial.structure.RoomSurvey;

/**
 * The altar's screen, server side: section 2's <b>structure panel</b> and section 5's <b>extraction</b>.
 *
 * <p>Section 2 calls that panel mandatory rather than a nicety, and gives the reason: free placement has no
 * "pattern complete" moment and obstruction dimming has no way for a player to reason about it unaided, so a
 * room the game understands and the player does not is the default outcome without it. It is also the half of
 * the feedback that in-world highlighting cannot give — <i>what do I not have yet</i>.
 *
 * <p><b>There are slots now, and the javadoc that used to say there never would be was right at the time.</b>
 * It argued that a row of slots under a read-only panel is furniture implying an interaction that is not there,
 * and that the ritual surface could not be built until the tome item and a cost existed. Extraction turns out
 * not to need either: section 5 prices it in essence and experience, both of which exist, and it consumes no
 * tome. So the interaction is real and the slots are what it is made of.
 *
 * <p><b>The selection rides in the button id.</b> {@code ServerboundContainerButtonClickPacket} carries a
 * {@code VarInt} at 26.2, so one click sends a bitmask of every ticked row — one message, carrying exactly what
 * the player was looking at. The alternative was a synced data slot holding the selection, which would have
 * meant the server owning a piece of transient UI state and a round trip per tick of a checkbox; a menu that
 * has to be asked before it can be drawn is a menu that feels broken on any latency at all. Nothing is trusted:
 * the server rebuilds the candidate list from the stack in the slot and reads the mask against <i>that</i>.
 *
 * <p><b>The library size is a snapshot, like the survey, and the essence is not.</b> The client needs all three
 * to show the same verdict the server will reach, and they have different costs: the survey is a room scan, the
 * library is a walk over every shelf, and the balance is a synced field. The two expensive ones are sent once
 * through the extra-data buffer and the cheap one is re-read every frame. The consequence is stated rather than
 * hidden — file something into the library from a second altar and this one's panel will quote the old figure
 * until it is reopened — and the server's own check is what makes that a display lag rather than an exploit.
 *
 * <p><b>The survey is rebuilt client-side rather than pre-formatted on the server</b>, so that
 * {@link RoomSurvey}'s own arithmetic — the diminishing curve, the storage rule, the refusal to answer the
 * wrong question for a role — is the single source of truth for both sides. Sending finished strings would
 * have meant the server deciding what the panel says, which is the arrangement where a display bug and a
 * gameplay bug become indistinguishable.
 */
public class AltarMenu extends AbstractContainerMenu {
    /** The player's ordinary inventory is the 36 slots immediately after the altar's input slot. */
    public static final int INPUT_SLOT = 0;
    private static final int PLAYER_INVENTORY_SLOTS = 36;

    private static final EquipmentSlot[] ARMOUR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static final Map<EquipmentSlot, Identifier> EMPTY_ARMOUR_ICONS = Map.of(
        EquipmentSlot.HEAD, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,
        EquipmentSlot.CHEST, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
        EquipmentSlot.LEGS, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
        EquipmentSlot.FEET, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS);

    /**
     * Sent beside an extraction mask whose one row is Mending a seal still owes the library — the free removal
     * {@link AeSealStrip} describes. Its own bit rather than something derived from the rows, because the same
     * row on an unsealed item is an ordinary paid pull and the server must not guess which the player meant.
     */
    public static final int FILE_OWED_FLAG = 1 << 29;

    /**
     * The enchanting page: the low bits are the offer, 0 to 2, or {@link #REROLL} for a new set of offers. The
     * highest bit a positive {@code VarInt} button id can carry, so no other flag can ever reach it.
     */
    public static final int ENCHANT_FLAG = 1 << 30;

    public static final int REROLL = EnchantingTab.OFFERS;

    /** Disjoint from extraction's six row bits and its two curse-fate bits. */
    public static final int INSCRIPTION_FLAG = 1 << 28;
    public static final int PREPARE_OFFERINGS_FLAG = 1 << 27;
    public static final int WITHDRAW_BOOK_FLAG = 1 << 26;
    private static final int PAGE_STATE_FLAG = 1 << 25;
    private static final int LIBRARY_SOURCE_FLAG = 1 << 24;
    private static final int INSCRIPTION_STATE_FLAG = 1 << 23;
    public static final int REPAIR_FLAG = 1 << 22;
    public static final int ARTIFACT_FLAG = 1 << 19;
    private int blankRunes;

    public static int repairButtonId(AeAltarRepair.Pool pool) {
        return REPAIR_FLAG | pool.ordinal();
    }

    public static int inscriptionButtonId(int catalogIndex, int level, AeInscription.Source source) {
        if (catalogIndex < 0 || catalogIndex > 0xffff || level < 1 || level > 255) {
            throw new IllegalArgumentException("invalid inscription selection");
        }
        return INSCRIPTION_FLAG | (source == AeInscription.Source.LIBRARY ? LIBRARY_SOURCE_FLAG : 0)
            | (catalogIndex << 8) | level;
    }

    public static int prepareOfferingsButtonId(int catalogIndex, int level) {
        return inscriptionButtonId(catalogIndex, level, AeInscription.Source.CRAFT) | PREPARE_OFFERINGS_FLAG;
    }

    /** Identifies one row in the library snapshot for a server-authoritative one-book withdrawal. */
    public static int withdrawBookButtonId(int libraryIndex) {
        if (libraryIndex < 0 || libraryIndex > 0xffff) {
            throw new IllegalArgumentException("invalid library selection");
        }
        return WITHDRAW_BOOK_FLAG | libraryIndex;
    }

    public static int pageStateButtonId(AltarLayout.Page page) {
        return PAGE_STATE_FLAG | page.ordinal();
    }

    public static int inscriptionStateButtonId(int catalogIndex, int level, AeInscription.Source source) {
        if (catalogIndex < 0 || catalogIndex > 0x7fff || level < 1 || level > 255) {
            throw new IllegalArgumentException("invalid saved inscription selection");
        }
        return INSCRIPTION_STATE_FLAG | (source == AeInscription.Source.LIBRARY ? LIBRARY_SOURCE_FLAG : 0)
            | (level << 15) | catalogIndex;
    }

    /**
     * Where the chosen curse's fate sits in the button id.
     *
     * <p>Far above {@code AltarLayout.MAX_ROWS} on purpose, so growing the row limit can never reach it — and
     * well inside the positive range of the {@code VarInt} the button packet carries at 26.2, so the click is
     * still a positive id when only this is set.
     *
     * <p><b>Two bits rather than one flag</b>, because section 6's choice turned out to be three-way: the user
     * settled that the player picks between filing the curse, minting it onto a book, and destroying it. A
     * single {@code DESTROY_FLAG} could only ever have carried two of those.
     */
    public static final int FATE_SHIFT = 20;

    /** The two bits {@link #FATE_SHIFT} names, as a mask. */
    public static final int FATE_MASK = 0b11 << FATE_SHIFT;

    /** That fate, as a button id can carry it. */
    public static int fateBits(CurseFate fate) {
        return fate.ordinal() << FATE_SHIFT;
    }

    private final ContainerLevelAccess access;

    private final Player player;

    /**
     * The enchanting page's lapis well: the altar's own container on the server, a synced local one on the client,
     * exactly as the worked item's slot is. When it is empty the page draws on the room's ritual storage instead;
     * the user's answer. {@code AltarBlockEntity} says why it is kept in the altar.
     */
    private final Container lapis;

    /** The lapis well's index in {@link #slots}, after every slot that existed before it. */
    public static final int LAPIS_SLOT = 1 + 36 + 4 + 1;

    /**
     * The three offers' vanilla requirements, computed on the server and synced. 0 means no offer.
     *
     * <p>Only the costs and the seed travel: the lists are recomputed on the client from them with vanilla's own
     * function — {@link AeEnchantingTable#offer} — so every enchantment an offer gives can be shown without a
     * payload. The seed goes in two halves because a data slot is a {@code short} on the wire.
     */
    private final int[] offerCosts = new int[EnchantingTab.OFFERS];

    private final DataSlot seedLow = DataSlot.standalone();

    private final DataSlot seedHigh = DataSlot.standalone();

    /** Unreserved lapis in the room's ritual storage, kept live because the page spends it. */
    private final DataSlot storedLapis = DataSlot.standalone();

    private final RoomSurvey room;

    /**
     * How many books the room's shelves already hold, as of the moment the screen opened.
     *
     * <p>Sent rather than derived because the client cannot walk the shelves: they are block entities in a
     * radius it has no reason to have loaded the contents of. Capacity is derivable on both sides — shelf count
     * times a constant — so only the used half travels.
     */
    private int librarySize;
    private int blankBooks;
    private AeInscription.Offerings ritualStock;
    private final AeInscription.Offerings offerings;
    private final AltarViewState openingViewState;
    private AltarLayout.Page page;
    private Library library;
    private final RegistryAccess registries;
    private final List<BlockPos> pedestalPositions;
    private final List<Holder<Enchantment>> inscriptionCatalog;

    /**
     * The item being worked on.
     *
     * <p>The server slot is the altar block entity's persistent container. The client uses a local container
     * that receives ordinary slot synchronisation; it never owns the saved stack.
     */
    private final Container input;

    /** Server side: built from the altar's cached survey and its shelves. */
    public AltarMenu(int containerId, Inventory inventory, ContainerLevelAccess access, RoomSurvey room,
                     int librarySize) {
        this(containerId, inventory, access, room, librarySize, 0,
            new AeInscription.Offerings(0, 0, 0, 0), AltarViewState.DEFAULT,
            new AeInscription.Offerings(0, 0, 0, 0), Library.EMPTY);
    }

    public AltarMenu(int containerId, Inventory inventory, ContainerLevelAccess access, RoomSurvey room,
                     int librarySize, AeInscription.Offerings offerings, Library library) {
        this(containerId, inventory, access, room, librarySize, 0, offerings, library);
    }

    public AltarMenu(int containerId, Inventory inventory, ContainerLevelAccess access, RoomSurvey room,
                     int librarySize, int blankBooks, AeInscription.Offerings offerings, Library library) {
        this(containerId, inventory, access, room, librarySize, blankBooks,
            new AeInscription.Offerings(0, 0, 0, 0), AltarViewState.DEFAULT, offerings, library);
    }

    public AltarMenu(int containerId, Inventory inventory, ContainerLevelAccess access, RoomSurvey room,
                     int librarySize, int blankBooks, AeInscription.Offerings ritualStock,
                     AltarViewState openingViewState, AeInscription.Offerings offerings, Library library) {
        super(AeMenus.ALTAR.get(), containerId);
        this.access = access;
        this.player = inventory.player;
        this.room = room;
        this.librarySize = librarySize;
        this.blankBooks = blankBooks;
        this.blankRunes = access.evaluate((level, pos) -> level instanceof ServerLevel server
            && level.getBlockEntity(pos) instanceof AltarBlockEntity altar ? altar.blankRunes(server) : 0, 0);
        this.ritualStock = ritualStock;
        this.offerings = offerings;
        this.openingViewState = openingViewState;
        this.page = openingViewState.page();
        this.library = library;
        this.registries = inventory.player.level().registryAccess();
        this.inscriptionCatalog = AeInscription.catalog(this.registries);
        this.pedestalPositions = this.access.evaluate(
            (level, pos) -> AltarScan.componentsOf(level, pos, ComponentRole.PEDESTAL), List.of());
        this.input = inventory.player.level().isClientSide()
            ? new SimpleContainer(1)
            : this.access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof AltarBlockEntity altar
                ? altar.itemContainer() : new SimpleContainer(1), new SimpleContainer(1));
        this.lapis = inventory.player.level().isClientSide()
            ? new SimpleContainer(1)
            : this.access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof AltarBlockEntity altar
                ? altar.lapisContainer() : new SimpleContainer(1), new SimpleContainer(1));

        // Anything may go in, including a bare stick. A slot that silently refused would leave the player
        // guessing; the verdict has a sentence for every reason it will not proceed, and "this has nothing to
        // take" is one of them.
        //
        // Positioned from AltarLayout and not from anything about this room: the panel is a fixed size now, so
        // the slot is in the same place whatever the player has built. It used to move down as the room grew
        // absent roles, which was the panel growing a line per role -- see that class for why it does not.
        this.addSlot(new Slot(this.input, INPUT_SLOT, AltarLayout.slotX() + 1, AltarLayout.slotY() + 1) {
            @Override
            public boolean isActive() {
                return AltarMenu.this.page != AltarLayout.Page.STORAGE;
            }

            // The item is being worked. The altar closes every screen on it when a ritual begins and will not
            // open while one runs, so this is the backstop for a screen that was somehow still open.
            @Override
            public boolean mayPickup(Player player) {
                return !AltarMenu.this.ritualRunning() && super.mayPickup(player);
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return !AltarMenu.this.ritualRunning() && super.mayPlace(stack);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                AltarMenu.this.slotsChanged(AltarMenu.this.input);
            }
        });
        int inventoryY = AltarLayout.inventoryY(ComponentRole.values().length);
        this.addInventoryExtendedSlots(inventory, AltarLayout.inventoryX(), inventoryY);
        this.addInventoryHotbarSlots(inventory, AltarLayout.inventoryX(),
            AltarLayout.hotbarY(ComponentRole.values().length));
        this.addEquipmentSlots(inventory);
        this.addEnchantingSlots();
    }

    /** The lapis well and the synced figures the enchanting page draws from. Last, so no index before moves. */
    private void addEnchantingSlots() {
        this.addSlot(new Slot(this.lapis, 0, AltarLayout.lapisSlotX() + 1, AltarLayout.lapisSlotY() + 1) {
            @Override
            public boolean isActive() {
                return AltarMenu.this.page == AltarLayout.Page.ENCHANTING;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.LAPIS_LAZULI);
            }

            @Override
            public Identifier getNoItemIcon() {
                // Vanilla's own sprite, named rather than borrowed: EnchantmentMenu keeps its constant private.
                return Identifier.withDefaultNamespace("container/slot/lapis_lazuli");
            }
        });
        for (int slot = 0; slot < EnchantingTab.OFFERS; slot++) {
            this.addDataSlot(DataSlot.shared(this.offerCosts, slot));
        }
        this.addDataSlot(this.seedLow);
        this.addDataSlot(this.seedHigh);
        this.addDataSlot(this.storedLapis);
        if (!this.player.level().isClientSide()) {
            this.refreshOffers();
        }
    }

    /** One offer's vanilla level requirement, or 0 where there is none. Correct on both sides. */
    public int offerCost(int slot) {
        return this.offerCosts[slot];
    }

    /** The player's enchantment seed, as the server last sent it. */
    public int enchantingSeed() {
        return (this.seedHigh.get() & 0xFFFF) << 16 | (this.seedLow.get() & 0xFFFF);
    }

    /** Lapis the page can spend: the well, then the room's ritual storage. */
    public int lapisAvailable() {
        return this.lapis.getItem(0).getCount() + Math.max(0, this.storedLapis.get());
    }

    public int lapisInWell() {
        return this.lapis.getItem(0).getCount();
    }

    /** What one offer will give. The same function the server enchants with, on the synced seed and cost. */
    public List<EnchantmentInstance> offer(int slot) {
        return AeEnchantingTable.offer(this.registries, this.input(), this.enchantingSeed(), slot,
            this.offerCosts[slot], this.room.steps(ComponentRole.BRAZIER));
    }

    /** The room's enchanting power, from the survey this screen opened with. */
    public int enchantingPower() {
        return EnchantingTab.power(this.room);
    }

    /**
     * Recomputes the three offers and the figures beside them. Server side.
     *
     * <p>The power is read off the altar's own survey rather than the one the screen opened with, so a room
     * rebuilt with the screen open is reflected at the next refresh; the commit checks the two still agree.
     */
    private void refreshOffers() {
        this.access.execute((level, pos) -> {
            if (!(level instanceof ServerLevel server)
                    || !(server.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
                return;
            }
            int seed = this.player.getEnchantmentSeed();
            RoomSurvey survey = altar.survey(server);
            int[] costs = AeEnchantingTable.costs(server, pos, this.input(), seed, EnchantingTab.power(survey),
                survey.has(ComponentRole.BRAZIER));
            System.arraycopy(costs, 0, this.offerCosts, 0, costs.length);
            this.seedLow.set(seed & 0xFFFF);
            this.seedHigh.set(seed >>> 16);
            this.storedLapis.set(Math.min(Short.MAX_VALUE, altar.ritualStock(server).lapis()));
        });
        this.broadcastChanges();
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == this.input && !this.player.level().isClientSide()) {
            this.refreshOffers();
        }
    }

    /** Armour and offhand surround the inventory grid in the empty side columns. */
    private void addEquipmentSlots(Inventory inventory) {
        for (int index = 0; index < ARMOUR_SLOTS.length; index++) {
            EquipmentSlot equipment = ARMOUR_SLOTS[index];
            this.addSlot(new ArmorSlot(inventory, inventory.player, equipment,
                equipment.getIndex(Inventory.INVENTORY_SIZE), AltarLayout.armourX(),
                AltarLayout.armourY(index, ComponentRole.values().length), EMPTY_ARMOUR_ICONS.get(equipment)));
        }

        this.addSlot(new Slot(inventory, Inventory.SLOT_OFFHAND, AltarLayout.offhandX(),
                AltarLayout.offhandY(ComponentRole.values().length)) {
            @Override
            public void setByPlayer(ItemStack stack, ItemStack previous) {
                inventory.player.onEquipItem(EquipmentSlot.OFFHAND, previous, stack);
                super.setByPlayer(stack, previous);
            }

            @Override
            public Identifier getNoItemIcon() {
                return InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD;
            }
        });
    }

    /** Client side, through {@code IContainerFactory} — the buffer carries the snapshot and the position. */
    public AltarMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, inventory, levelAccessOf(inventory, buffer.readBlockPos()), readSurvey(buffer),
            buffer.readVarInt(), buffer.readVarInt(), readOfferings(buffer), readViewState(buffer),
            readOfferings(buffer), readLibrary(buffer));
        this.blankRunes = buffer.readVarInt();
    }

    /** What the panel draws. Never null; an altar in a bare room answers zero to everything. */
    public RoomSurvey room() {
        return this.room;
    }

    /** Books already shelved, as of opening. See the field's javadoc for why this is a snapshot. */
    public int librarySize() {
        return this.librarySize;
    }

    /** Ordinary books available to become enchanted transport books when the screen opened. */
    public int blankBooks() {
        return this.blankBooks;
    }

    public int blankRunes() { return this.blankRunes; }

    public int blankCarriers(List<AeExtraction.Candidate> chosen) {
        int runes = (int) chosen.stream().filter(row -> aetherial.enchant.AeEnchantmentProfile.isRune(row.enchantment())).count();
        return this.blankRunes >= runes && this.blankBooks >= chosen.size() - runes ? chosen.size() : 0;
    }

    public AeInscription.Offerings ritualStock() {
        return this.ritualStock;
    }

    public AltarViewState openingViewState() {
        return this.openingViewState;
    }

    public AltarLayout.Page page() {
        return this.page;
    }

    public void setPage(AltarLayout.Page page) {
        this.page = page;
    }

    public AeInscription.Offerings offerings() {
        return this.access.evaluate((level, pos) -> AeInscription.Offerings.of(
            this.pedestalPositions.stream()
                .map(level::getBlockEntity)
                .filter(PedestalBlockEntity.class::isInstance)
                .map(PedestalBlockEntity.class::cast)
                .map(PedestalBlockEntity::offering)
                .toList()), this.offerings);
    }

    public Library library() {
        return this.library;
    }

    /** Removes one row count from this menu's snapshot after a successful or locally predicted withdrawal. */
    public boolean removeFromLibrarySnapshot(LibraryEntry entry) {
        var remaining = this.library.remove(entry);
        remaining.ifPresent(value -> this.library = value);
        return remaining.isPresent();
    }

    public List<Holder<Enchantment>> inscriptionCatalog() {
        return this.inscriptionCatalog;
    }

    public AeInscription.Verdict inscriptionVerdict(Holder<Enchantment> enchantment, int level,
                                                    AeInscription.Source source, Player player) {
        return AeInscription.check(this.registries, this.input(), enchantment, level, source,
            this.room, this.offerings(), this.library, AePurse.readingAltar(player));
    }

    /** Preview from positions found on open; pedestal block entities and the player's purse are read live. */
    public AeAltarRepair.Quote repairQuote(AeAltarRepair.Pool pool, Player player) {
        return AeAltarRepair.quote(player.level(), this.registries, this.input(), pool,
            AePurse.readingAltar(player), this.pedestalPositions);
    }

    /** What is in the altar's slot right now. Correct on both sides — slots are synced. */
    public ItemStack input() {
        return this.input.getItem(INPUT_SLOT);
    }

    /** Everything on the item in the slot, in the order both sides agree on. */
    public List<AeExtraction.Candidate> candidates() {
        return AeExtraction.candidates(this.input());
    }

    /**
     * The candidates a bitmask selects, refusing anything out of range.
     *
     * <p>Shared by the screen — which builds the mask — and the server, which is handed it. One reading of a
     * mask, so a row the player ticked and an enchantment the altar pulled cannot be two different things.
     *
     * <p>Bits past {@link AltarLayout#MAX_ROWS} are ignored rather than honoured. The screen cannot draw those
     * rows, so a mask that names one did not come from a player looking at a panel.
     */
    public List<AeExtraction.Candidate> chosen(int mask) {
        List<AeExtraction.Candidate> all = this.candidates();
        List<AeExtraction.Candidate> picked = new ArrayList<>();
        for (int index = 0; index < Math.min(all.size(), AltarLayout.MAX_ROWS); index++) {
            if ((mask & (1 << index)) != 0) {
                picked.add(all.get(index));
            }
        }
        return picked;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, AeBlocks.ALTAR.get());
    }

    /** Whether this screen belongs to the altar at that position. */
    public boolean isAt(BlockPos pos) {
        return this.access.evaluate((level, at) -> at.equals(pos), false);
    }

    /** Whether the altar is mid-ritual. Correct on both sides. */
    private boolean ritualRunning() {
        return this.access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof AltarBlockEntity altar
            && altar.ritualRunning(), false);
    }

    /**
     * Commits whichever of the two extractions the selection describes. The button id <i>is</i> the selection —
     * see the class javadoc.
     *
     * <p><b>There is no mode bit, and that is deliberate.</b> Section 5's over-cap ritual is a different
     * operation with a different price, a different batch rule and a real failure chance, and the obvious way
     * to reach it would be a toggle the player sets first. A hidden mode is the shape of every accidental
     * gamble ever shipped. So the operation is <i>derived from the rows that are ticked</i>: an over-cap row
     * means the ritual, and the screen changes the button's label, the price and the stated odds in front of
     * the player before they can press it. A mixed selection belongs to neither and is refused by both —
     * {@code ExtractionVerdict.OVER_CAP_NEEDS_RITUAL} on one side and {@code OverCapVerdict.NOT_OVER_CAP} on
     * the other — which is also why the server derives it from its own candidate list rather than from
     * anything the client said.
     *
     * <p>Server side only in practice, because that is where the packet lands; the guard is against a client
     * that calls it locally to feel responsive, which would run the ritual against a world it cannot change and
     * report an answer the server never agreed to.
     *
     * <p><b>A commit begins a ritual; it does not perform one.</b> Section 3: the GUI is for the decision and the
     * world is for the drama. The verdict is asked here, against the real world, so a refusal still costs
     * nothing and still happens with the screen open; an allowed commit hands the operation to the altar as a
     * rite, the screen closes, and the price, the roll and the result play out at the altar over the next few
     * seconds. {@code ActiveRitual} carries the order it does them in.
     *
     * <p>Returns true when the click was understood, not when the ritual succeeded. That is what the
     * superclass's contract means by the boolean, and a refusal is a perfectly well-understood click.
     */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId <= 0 || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }

        if ((buttonId & ENCHANT_FLAG) != 0) {
            int choice = buttonId & ~ENCHANT_FLAG;
            return choice == REROLL ? this.reroll(serverPlayer)
                : choice >= 0 && choice < EnchantingTab.OFFERS && this.enchant(serverPlayer, choice);
        }
        if ((buttonId & ARTIFACT_FLAG) != 0) {
            int index = buttonId & ~ARTIFACT_FLAG;
            var recipes = aetherial.artifact.AeArtifactCrafting.recipes();
            if (this.page != AltarLayout.Page.ARTIFACTS || index < 0 || index >= recipes.size()) return false;
            this.access.execute((level, pos) -> {
                if (!(level instanceof ServerLevel server) || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)
                        || altar.ritualRunning() || !altar.item().isEmpty()) return;
                var result = aetherial.artifact.AeArtifactCrafting.craft(server, altar, recipes.get(index).id(),
                    serverPlayer.hasInfiniteMaterials());
                if (result.succeeded()) altar.itemContainer().setItem(0, result.output());
                else serverPlayer.sendSystemMessage(Component.translatable("message.aetherial.artifact.needs_ingredients"));
            });
            return true;
        }
        if ((buttonId & REPAIR_FLAG) != 0) {
            int selected = buttonId & ~REPAIR_FLAG;
            if (selected >= AeAltarRepair.Pool.values().length || this.page != AltarLayout.Page.REPAIR) {
                return false;
            }
            AeAltarRepair.Pool pool = AeAltarRepair.Pool.values()[selected];
            this.access.execute((level, pos) -> {
                if (!(level instanceof ServerLevel serverLevel)
                        || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) return;
                AeAltarRepair.Quote quote = AeAltarRepair.quote(level, pos, this.registries,
                    altar.item(), pool, AePurse.forAltar(serverPlayer));
                if (quote.allowed()) {
                    altar.beginRitual(serverLevel, new RepairRite(quote), AeRitualParty.of(serverPlayer));
                }
            });
            return true;
        }
        if ((buttonId & FILE_OWED_FLAG) != 0) {
            return this.fileOwedMending(serverPlayer, buttonId & ~FILE_OWED_FLAG);
        }
        if ((buttonId & INSCRIPTION_FLAG) != 0) {
            if ((buttonId & PREPARE_OFFERINGS_FLAG) != 0) {
                return this.prepareOfferings(serverPlayer, buttonId);
            }
            return this.inscribe(serverPlayer, buttonId);
        }
        if ((buttonId & WITHDRAW_BOOK_FLAG) != 0) {
            return this.withdrawBook(serverPlayer, buttonId & 0xffff);
        }
        if ((buttonId & PAGE_STATE_FLAG) != 0) {
            int ordinal = buttonId & 0x7;
            if (ordinal >= AltarLayout.Page.values().length) return false;
            this.page = AltarLayout.Page.values()[ordinal];
            this.access.execute((level, pos) -> {
                if (level.getBlockEntity(pos) instanceof AltarBlockEntity altar) altar.setViewPage(this.page);
            });
            return true;
        }
        if ((buttonId & INSCRIPTION_STATE_FLAG) != 0) {
            int catalogIndex = buttonId & 0x7fff;
            int inscriptionLevel = (buttonId >>> 15) & 0xff;
            if (catalogIndex >= this.inscriptionCatalog.size() || inscriptionLevel < 1) return false;
            AeInscription.Source source = (buttonId & LIBRARY_SOURCE_FLAG) != 0
                ? AeInscription.Source.LIBRARY : AeInscription.Source.CRAFT;
            String enchantmentId = this.inscriptionCatalog.get(catalogIndex).unwrapKey()
                .orElseThrow().identifier().toString();
            this.access.execute((level, pos) -> {
                if (level.getBlockEntity(pos) instanceof AltarBlockEntity altar) {
                    altar.setInscriptionView(enchantmentId, inscriptionLevel, source);
                }
            });
            return true;
        }

        this.access.execute((level, pos) -> {
            if (!(level instanceof ServerLevel serverLevel)
                    || !(serverLevel.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
                return;
            }

            ItemStack stack = this.input();
            List<AeExtraction.Candidate> chosen = this.chosen(buttonId);
            Purse purse = AePurse.forAltar(serverPlayer);

            AltarRite rite;
            if (chosen.stream().anyMatch(AeExtraction.Candidate::curse)) {
                CurseFate fate = fateOf(buttonId);
                if (!AeCurseRemoval.verdict(serverLevel, altar, purse, stack, chosen, fate).allowed()) {
                    return;
                }
                rite = new CurseRite(chosen, fate,
                    altar.survey(serverLevel).steps(ComponentRole.WARDING_OBELISK));
            } else if (chosen.stream().anyMatch(AeExtraction.Candidate::overCap)) {
                if (!AeOverCapExtraction.verdict(serverLevel, altar, purse, stack, chosen).allowed()) {
                    return;
                }
                rite = new OverCapRite(chosen,
                    AeOverCapExtraction.failureChance(altar.survey(serverLevel), chosen));
            } else {
                if (!AeExtraction.verdict(serverLevel, altar, purse, stack, chosen).allowed()) {
                    return;
                }
                rite = new ExtractionRite(chosen);
            }
            altar.beginRitual(serverLevel, rite, AeRitualParty.of(serverPlayer));
        });
        return true;
    }

    /**
     * Files Mending a seal still owes into the shelves, for no essence and no experience — but with an Unbinding
     * Stone in the room and a blank book spent, as any extraction needs.
     *
     * <p>Instant rather than a staged ritual, like filing a book by Shift-right-click: it costs no currency and
     * rolls nothing, so a ritual would be a wait with no drama and no price to stage. Refused while a ritual works
     * the item, and refused with {@code MendingFiling}'s own line otherwise — which leaves Mending owed.
     */
    private boolean fileOwedMending(ServerPlayer player, int mask) {
        List<AeExtraction.Candidate> chosen = this.chosen(mask);
        if (chosen.size() != 1 || !AeSealStrip.isOwed(this.input(), chosen.getFirst().enchantment())) {
            return false;
        }
        AeExtraction.Candidate owed = chosen.getFirst();
        this.access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar) || altar.ritualRunning()) {
                return;
            }
            var filing = AeSealStrip.fileOwed(level, altar, this.input(), player.hasInfiniteMaterials());
            if (!filing.files()) {
                player.sendSystemMessage(Component.translatable(filing.messageKey()), true);
                return;
            }
            if (!player.hasInfiniteMaterials()) this.blankBooks = Math.max(0, this.blankBooks - 1);
            this.library = this.library.add(AeLibrary.entryOf(owed.enchantment(), owed.level()), Integer.MAX_VALUE)
                .orElseThrow();
            this.librarySize++;
            this.input.setChanged();
            this.broadcastChanges();
            player.sendSystemMessage(Component.translatable("message.aetherial.library.filed_owed"), true);
        });
        return true;
    }

    /**
     * Takes one of the three offers — vanilla's enchanting table, priced by {@link EnchantingTab}.
     *
     * <p>Mirrors vanilla's {@code EnchantmentMenu.clickMenuButton} in everything but the price: the seed moves on,
     * the item is enchanted through its own {@code applyEnchantments} (so a book becomes an enchanted book the way
     * vanilla makes one), the stat and the advancement trigger fire. Refused, with nothing taken, when the offer
     * the player was looking at is no longer the offer the server would make — the room changed under an open
     * screen — and the screen is sent the new one.
     */
    private boolean enchant(ServerPlayer player, int slot) {
        this.access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar) || altar.ritualRunning()) {
                return;
            }
            ItemStack item = this.input();
            int seed = player.getEnchantmentSeed();
            RoomSurvey survey = altar.survey(level);
            int[] costs = AeEnchantingTable.costs(level, pos, item, seed, EnchantingTab.power(survey),
                survey.has(ComponentRole.BRAZIER));
            if (!Arrays.equals(costs, this.offerCosts)) {
                this.refreshOffers();
                player.sendSystemMessage(Component.translatable("message.aetherial.enchanting.offers_changed"), true);
                return;
            }
            int cost = costs[slot];
            List<EnchantmentInstance> chosen = AeEnchantingTable.offer(level.registryAccess(), item, seed, slot, cost,
                survey.steps(ComponentRole.BRAZIER));
            if (chosen.isEmpty()) {
                return;
            }

            int levels = EnchantingTab.levelPrice(slot, cost, player.experienceLevel);
            int lapisCost = EnchantingTab.lapisPrice(slot);
            boolean free = player.hasInfiniteMaterials();
            if (slot == EnchantingTab.FOURTH) {
                this.beginFourth(level, altar, player, chosen, levels, lapisCost, free);
                return;
            }
            if (!free && player.experienceLevel < levels) {
                player.sendSystemMessage(Component.translatable("message.aetherial.enchanting.needs_levels",
                    levels), true);
                return;
            }
            if (!free && !this.spendLapis(level, altar, lapisCost)) {
                player.sendSystemMessage(Component.translatable("message.aetherial.enchanting.needs_lapis",
                    lapisCost), true);
                return;
            }

            // 26.2 always subtracts this argument, even in Creative; reseeding still needs the call.
            player.onEnchantmentPerformed(item, free ? 0 : levels);
            ItemStack result = item.getItem().applyEnchantments(item, chosen);
            AeIntegrityGrant.ensureFor(level.registryAccess(), result);
            this.input.setItem(INPUT_SLOT, result);
            net.neoforged.neoforge.common.CommonHooks.onPlayerEnchantItem(player, result, chosen);
            player.awardStat(Stats.ENCHANT_ITEM);
            CriteriaTriggers.ENCHANTED_ITEM.trigger(player, result, levels);
            level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F,
                level.getRandom().nextFloat() * 0.1F + 0.9F);
            this.refreshOffers();
        });
        return true;
    }

    /**
     * The fourth offer: checked here, then handed to the altar as a quick rite that takes the price as it goes.
     *
     * <p>Everything is checked before anything moves, so a refusal costs nothing, and the levels are turned into
     * the experience points they are worth to this player now — the currency a rite can take in instalments.
     */
    private void beginFourth(ServerLevel level, AltarBlockEntity altar, ServerPlayer player,
                             List<EnchantmentInstance> chosen, int levels, int lapisCost, boolean free) {
        Purse purse = AePurse.forAltar(player);
        String refusal = null;
        if (!free && purse.essence() < EnchantingTab.FOURTH_ESSENCE) {
            refusal = "message.aetherial.enchanting.needs_essence";
        } else if (!free && player.experienceLevel < levels) {
            refusal = "message.aetherial.enchanting.needs_levels";
        } else if (!free && altar.lapisAvailable(level) < lapisCost) {
            refusal = "message.aetherial.enchanting.needs_lapis";
        }
        if (refusal != null) {
            player.sendSystemMessage(Component.translatable(refusal, refusal.endsWith("lapis") ? lapisCost
                : refusal.endsWith("levels") ? levels : EnchantingTab.FOURTH_ESSENCE), true);
            return;
        }
        int points = free ? 0
            : aetherial.extract.ExperiencePoints.total(player.experienceLevel, player.experienceProgress)
                - aetherial.extract.ExperiencePoints.total(player.experienceLevel - levels, player.experienceProgress);
        aetherial.ritual.RitualCost price = free ? aetherial.ritual.RitualCost.FREE
            : new aetherial.ritual.RitualCost(EnchantingTab.FOURTH_ESSENCE, points, lapisCost, 0, 0, 0);
        altar.beginRitual(level, new aetherial.ritual.EnchantingRite(chosen, price), AeRitualParty.of(player));
    }

    /**
     * A new set of offers, for {@value EnchantingTab#REROLL_LAPIS} lapis.
     *
     * <p>Moves the player's enchantment seed on exactly as enchanting does — vanilla's own
     * {@code onEnchantmentPerformed}, charged nothing in levels — so the reroll and the table can never disagree
     * about what "the next offers" are, and a vanilla table beside the altar shows the rerolled set too.
     */
    private boolean reroll(ServerPlayer player) {
        this.access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar) || altar.ritualRunning()) {
                return;
            }
            if (!player.hasInfiniteMaterials() && !this.spendLapis(level, altar, EnchantingTab.REROLL_LAPIS)) {
                player.sendSystemMessage(Component.translatable("message.aetherial.enchanting.needs_lapis",
                    EnchantingTab.REROLL_LAPIS), true);
                return;
            }
            player.onEnchantmentPerformed(ItemStack.EMPTY, 0);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
            this.refreshOffers();
        });
        return true;
    }

    private boolean spendLapis(ServerLevel level, AltarBlockEntity altar, int count) {
        return altar.spendLapis(level, count);
    }

    /** Takes one stored entry from the real shelves and returns that same physical book. */
    private boolean withdrawBook(ServerPlayer player, int libraryIndex) {
        List<LibraryEntry> entries = this.library.entries();
        if (libraryIndex < 0 || libraryIndex >= entries.size()) {
            return false;
        }
        LibraryEntry entry = entries.get(libraryIndex);
        this.access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
                return;
            }
            ItemStack book = altar.takeBook(level, entry);
            if (book.isEmpty()) {
                return;
            }
            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
            this.removeFromLibrarySnapshot(entry);
            this.librarySize--;
            this.broadcastChanges();
        });
        return true;
    }

    private boolean prepareOfferings(ServerPlayer player, int buttonId) {
        int catalogIndex = (buttonId >>> 8) & 0xffff;
        int requestedLevel = buttonId & 0xff;
        if ((buttonId & LIBRARY_SOURCE_FLAG) != 0 || catalogIndex >= this.inscriptionCatalog.size()
                || requestedLevel < 1) return false;
        this.access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) return;
            AeOfferingPreparation.Result result = AeOfferingPreparation.prepare(level, altar, this.input(),
                this.inscriptionCatalog.get(catalogIndex), requestedLevel, player.hasInfiniteMaterials());
            player.sendSystemMessage(Component.translatable("message.aetherial.preparation."
                + result.name().toLowerCase(java.util.Locale.ROOT)), true);
            if (result == AeOfferingPreparation.Result.LAUNCHED) player.closeContainer();
        });
        return true;
    }

    private boolean inscribe(ServerPlayer player, int buttonId) {
        int catalogIndex = (buttonId >>> 8) & 0xffff;
        int level = buttonId & 0xff;
        List<Holder<Enchantment>> catalog = this.inscriptionCatalog();
        if (catalogIndex >= catalog.size() || level < 1) {
            return false;
        }
        AeInscription.Source source = (buttonId & LIBRARY_SOURCE_FLAG) != 0
            ? AeInscription.Source.LIBRARY : AeInscription.Source.CRAFT;
        this.access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel levelWorld)
                    || !(levelWorld.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
                return;
            }
            Holder<Enchantment> enchantment = catalog.get(catalogIndex);
            AeInscription.Verdict verdict = AeInscription.verdict(levelWorld, altar, AePurse.forAltar(player),
                this.input(), enchantment, level, source);
            if (!verdict.allowed()) {
                player.sendSystemMessage(Component.translatable("gui.aetherial.altar.inscription.refused."
                    + verdict.name().toLowerCase(java.util.Locale.ROOT)), true);
                return;
            }
            InscriptionCost.Price price = AeInscription.price(this.input(), enchantment, level, source);
            altar.beginRitual(levelWorld, new InscriptionRite(enchantment, level, source, price),
                AeRitualParty.of(player));
        });
        return true;
    }

    /**
     * Which fate the click asked for.
     *
     * <p>The one piece of this screen that is <b>not</b> derivable from the ticked rows, because it is a
     * decision about an operation rather than about an enchantment — so it rides in two bits beside the mask.
     * They sit far above {@code AltarLayout.MAX_ROWS}, so they can never collide with a row, and
     * {@link #chosen} already ignores every bit up there.
     *
     * <p><b>An unrecognised value means {@link CurseFate#TO_LIBRARY}</b>, which is the first of the two fates
     * that conserve the curse. Two bits carry four values and the enum has three, so one is reachable from a
     * malformed packet — and it resolves to the option that destroys nothing, which is the right way round for
     * a rule section 6 states as conservation-unless-asked.
     */
    private static CurseFate fateOf(int buttonId) {
        int index = (buttonId & FATE_MASK) >>> FATE_SHIFT;
        CurseFate[] fates = CurseFate.values();
        return index < fates.length ? fates[index] : CurseFate.TO_LIBRARY;
    }

    /**
     * Gives the worked item back when the screen closes.
     *
     * <p>The altar holds nothing between visits, so an item left in the slot goes to the player's inventory or
     * to the floor rather than into the block. Without this the stack would simply cease to exist, because the
     * container it lives in is the menu.
     */
    @Override
    public void removed(Player player) {
        super.removed(player);
    }

    /** Shift-right-click files an enchanted book; ordinary Shift-click still uses quick move. */
    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput input, Player player) {
        if (input == ContainerInput.QUICK_MOVE && buttonNum == 1
                && slotIndex > INPUT_SLOT && slotIndex < this.slots.size()
                && (this.slots.get(slotIndex).getItem().is(Items.ENCHANTED_BOOK)
                    || aetherial.rune.AeRunes.isPrepared(this.slots.get(slotIndex).getItem()))) {
            if (!player.level().isClientSide()) {
                this.fileBook(player, this.slots.get(slotIndex));
            }
            return;
        }
        super.clicked(slotIndex, buttonNum, input, player);
    }

    private boolean fileBook(Player player, Slot slot) {
        return this.access.evaluate((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
                return false;
            }
            ItemStack book = slot.getItem();
            ItemEnchantments enchantments = aetherial.rune.AeRunes.enchantments(book);
            if (book.has(aetherial.registry.AeDataComponents.PHANTOM_GLIDER_WEAR)
                    && enchantments.size() != 1) return false;
            List<FiledBook> splitBooks = new ArrayList<>(enchantments.size());
            for (Holder<Enchantment> enchantment : enchantments.keySet()) {
                LibraryEntry entry = AeLibrary.entryOf(enchantment, enchantments.getLevel(enchantment));
                ItemStack filedBook = book.copyWithCount(1);
                if (enchantments.size() > 1) {
                    ItemEnchantments.Mutable single = new ItemEnchantments.Mutable(enchantments);
                    single.removeIf(held -> !held.equals(enchantment));
                    AeItemEnchantments.replace(filedBook, single.toImmutable());
                }
                splitBooks.add(new FiledBook(entry, filedBook));
            }
            splitBooks.sort(Comparator.comparing(FiledBook::entry));
            if (splitBooks.isEmpty()) {
                return false;
            }
            int blanksNeeded = player.hasInfiniteMaterials() ? 0 : splitBooks.size() - 1;
            if (!altar.fileAll(level, splitBooks.stream().map(FiledBook::stack).toList(), player.hasInfiniteMaterials())) {
                player.sendSystemMessage(Component.translatable(altar.blankBooks(level) < blanksNeeded
                    ? "gui.aetherial.altar.refused.needs_blank_books" : "message.aetherial.library.full"));
                return false;
            }
            for (FiledBook filed : splitBooks) {
                LibraryEntry entry = filed.entry();
                this.library = this.library.add(entry, Integer.MAX_VALUE).orElseThrow();
                this.librarySize++;
            }
            this.blankBooks = Math.max(0, this.blankBooks - blanksNeeded);
            book.shrink(1);
            if (book.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            this.broadcastChanges();
            player.sendSystemMessage(Component.translatable("message.aetherial.library.filed_book"));
            return true;
        }, false);
    }

    private record FiledBook(LibraryEntry entry, ItemStack stack) {}

    /**
     * Shift-click, both ways.
     *
     * <p>Was empty while the menu had no slots, and is now the ordinary two-way move: out of the altar's slot
     * into the player, and out of the player into the altar's slot. The player's own two blocks are
     * <b>deliberately not</b> wired to each other — shift-clicking in a container screen means "send this to
     * the other side", and a mod that also shuffled the hotbar into the backpack would be inventing a gesture.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack inSlot = slot.getItem();
        ItemStack before = inSlot.copy();
        int playerStart = INPUT_SLOT + 1;
        int playerInventoryEnd = playerStart + PLAYER_INVENTORY_SLOTS;

        if (slotIndex != INPUT_SLOT && this.page == AltarLayout.Page.STORAGE) {
            if (inSlot.is(Items.ENCHANTED_BOOK) || aetherial.rune.AeRunes.isPrepared(inSlot)) {
                if (player.level().isClientSide() || !this.fileBook(player, slot)) {
                    return ItemStack.EMPTY;
                }
                return before;
            }
            if (inSlot.is(Items.BOOK) || aetherial.rune.AeRunes.isBlank(inSlot) || RitualStorageBlockEntity.slotOf(inSlot) >= 0) {
                if (player.level().isClientSide() || this.storeSupply(player, slot) <= 0) {
                    return ItemStack.EMPTY;
                }
                return before;
            }
            // The worked-item slot is inactive and invisible on this page. Falling through to the ordinary
            // move would still put an unsupported stack into it, leaving the player with an item they cannot
            // see or retrieve until changing pages.
            return ItemStack.EMPTY;
        }

        if (slotIndex == INPUT_SLOT || slotIndex == LAPIS_SLOT) {
            if (!this.moveItemStackTo(inSlot, playerStart, playerInventoryEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (this.page == AltarLayout.Page.ENCHANTING && inSlot.is(Items.LAPIS_LAZULI)) {
            if (!this.moveItemStackTo(inSlot, LAPIS_SLOT, LAPIS_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(inSlot, INPUT_SLOT, playerStart, false)) {
            return ItemStack.EMPTY;
        }

        if (inSlot.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    private int storeSupply(Player player, Slot slot) {
        ItemStack stack = slot.getItem();
        boolean ordinaryBook = aetherial.block.BookStorageBlockEntity.isBlankCarrier(stack);
        boolean blankRune = aetherial.rune.AeRunes.isBlank(stack);
        int ritualSlot = RitualStorageBlockEntity.slotOf(stack);
        int moved = this.access.evaluate((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) return 0;
            return ordinaryBook ? altar.insertBlankBooks(level, stack) : altar.insertRitualItems(level, stack);
        }, 0);
        if (moved <= 0) {
            player.sendSystemMessage(Component.translatable(ordinaryBook
                ? "message.aetherial.book_storage.full" : "message.aetherial.ritual_storage.full"));
            return 0;
        }
        stack.shrink(moved);
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (ordinaryBook) {
            if (blankRune) this.blankRunes += moved; else this.blankBooks += moved;
        } else {
            this.ritualStock = addOffering(this.ritualStock, ritualSlot, moved);
        }
        this.broadcastChanges();
        return moved;
    }

    private static AeInscription.Offerings addOffering(AeInscription.Offerings stock, int slot, int count) {
        return new AeInscription.Offerings(
            stock.lapis() + (slot == 0 ? count : 0),
            stock.amethyst() + (slot == 1 ? count : 0),
            stock.diamonds() + (slot == 2 ? count : 0),
            stock.tomes() + (slot == 3 ? count : 0), stock.elytra());
    }

    /**
     * Writes a survey into the open buffer.
     *
     * <p>Kept here rather than on {@link RoomSurvey} because that class is game-free by rule — the arithmetic
     * has to unit-test without a game — and a stream codec is the most {@code net.minecraft} thing there is.
     *
     * <p>Roles go on the wire by <b>name</b>, not by ordinal. An ordinal is smaller and would make reordering
     * the enum a silent corruption of every open screen in a running game; the panel is opened by one player at
     * a time and the saving is a handful of bytes.
     */
    public static void writeSurvey(RegistryFriendlyByteBuf buffer, RoomSurvey survey) {
        buffer.writeVarInt(survey.tallies().size());
        survey.tallies().forEach((role, tally) -> {
            buffer.writeUtf(role.name());
            buffer.writeVarInt(tally.count());
            buffer.writeDouble(tally.effectiveCount());
        });
    }

    public static void writeInscriptionSnapshot(RegistryFriendlyByteBuf buffer, AltarMenu menu) {
        AeInscription.Offerings ritualStock = menu == null
            ? new AeInscription.Offerings(0, 0, 0, 0) : menu.ritualStock();
        writeOfferings(buffer, ritualStock);

        AltarViewState state = menu == null ? AltarViewState.DEFAULT : menu.openingViewState();
        buffer.writeVarInt(state.page().ordinal());
        buffer.writeUtf(state.enchantmentId());
        buffer.writeVarInt(state.level());
        buffer.writeVarInt(state.source().ordinal());

        AeInscription.Offerings offerings = menu == null
            ? new AeInscription.Offerings(0, 0, 0, 0) : menu.offerings();
        writeOfferings(buffer, offerings);

        Map<LibraryEntry, Integer> entries = menu == null ? Map.of() : menu.library().tallies();
        buffer.writeVarInt(entries.size());
        entries.forEach((entry, count) -> {
            buffer.writeUtf(entry.enchantmentId());
            buffer.writeVarInt(entry.level());
            buffer.writeVarInt(count);
        });
    }

    private static void writeOfferings(RegistryFriendlyByteBuf buffer, AeInscription.Offerings offerings) {
        buffer.writeVarInt(offerings.lapis());
        buffer.writeVarInt(offerings.amethyst());
        buffer.writeVarInt(offerings.diamonds());
        buffer.writeVarInt(offerings.tomes());
        buffer.writeVarInt(offerings.elytra());
        buffer.writeVarInt(offerings.artifacts().size());
        offerings.artifacts().forEach((path, count) -> { buffer.writeUtf(path); buffer.writeVarInt(count); });
    }

    private static AeInscription.Offerings readOfferings(RegistryFriendlyByteBuf buffer) {
        int lapis = buffer.readVarInt(), amethyst = buffer.readVarInt(), diamonds = buffer.readVarInt();
        int tomes = buffer.readVarInt(), elytra = buffer.readVarInt(), size = buffer.readVarInt();
        if (size < 0 || size > 20) throw new IllegalArgumentException("invalid artifact offering snapshot");
        Map<String, Integer> artifacts = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) artifacts.put(buffer.readUtf(), buffer.readVarInt());
        return new AeInscription.Offerings(lapis, amethyst, diamonds, tomes, elytra, artifacts);
    }

    private static AltarViewState readViewState(RegistryFriendlyByteBuf buffer) {
        AltarLayout.Page[] pages = AltarLayout.Page.values();
        AeInscription.Source[] sources = AeInscription.Source.values();
        int page = buffer.readVarInt();
        String enchantmentId = buffer.readUtf();
        int level = buffer.readVarInt();
        int source = buffer.readVarInt();
        return new AltarViewState(pages[Math.clamp(page, 0, pages.length - 1)], enchantmentId, level,
            sources[Math.clamp(source, 0, sources.length - 1)]);
    }

    private static Library readLibrary(RegistryFriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        Map<LibraryEntry, Integer> entries = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            LibraryEntry entry = new LibraryEntry(buffer.readUtf(), buffer.readVarInt());
            int count = buffer.readVarInt();
            if (i < 4096) entries.put(entry, count);
        }
        return Library.of(entries);
    }

    private static RoomSurvey readSurvey(RegistryFriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        Map<ComponentRole, RoomSurvey.Tally> tallies = new EnumMap<>(ComponentRole.class);

        for (int i = 0; i < size; i++) {
            String name = buffer.readUtf();
            int count = buffer.readVarInt();
            double effective = buffer.readDouble();

            // A role this client does not know is skipped rather than thrown on. The two sides are the same
            // jar in every ordinary case, and the one case where they are not -- a server a version ahead --
            // should cost a missing line on a panel rather than a disconnect.
            for (ComponentRole role : ComponentRole.values()) {
                if (role.name().equals(name)) {
                    tallies.put(role, new RoomSurvey.Tally(count, effective));
                    break;
                }
            }
        }
        return new RoomSurvey(tallies);
    }

    private static ContainerLevelAccess levelAccessOf(Inventory inventory, BlockPos pos) {
        return ContainerLevelAccess.create(inventory.player.level(), pos);
    }
}
